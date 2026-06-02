package com.chinadata.seed;

import com.chinadata.config.AppProperties;
import com.chinadata.entity.SysUser;
import com.chinadata.mapper.OrgNodeMapper;
import com.chinadata.mapper.RankingCategoryMapper;
import com.chinadata.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeedRunner implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final SysUserMapper userMapper;
    private final OrgNodeMapper orgMapper;
    private final RankingCategoryMapper rankingCatMapper;
    private final AppProperties props;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 1. 确保数据库文件目录存在
        ensureDbFile();

        // 2. 建表(幂等)
        runScript("db/schema.sql");

        // 2.1 schema 在线迁移(老库自动加新字段)
        migrateSchema();

        // 3. 节点(根 + 34 省级,若空)
        Long nodeCount = jdbc.queryForObject("SELECT COUNT(*) FROM node", Long.class);
        if (nodeCount == null || nodeCount == 0) {
            log.info("[seed] node 表为空,导入根节点 + 34 省级");
            runScript("db/seed-region.sql");
        }

        // 4. 架构数据:v1.8 起改用"容器节点 + 分类 + 数据行"模型,旧版种子作废,清空一次。
        //    用 meta 表的 schema_version 标记是否已清过,防止后续启动重复 DELETE。
        String ver = null;
        try {
            ver = jdbc.queryForObject("SELECT v FROM meta WHERE k='schema_version'", String.class);
        } catch (Exception ignore) {}
        if (!"v1.8".equals(ver)) {
            log.info("[seed] 检测到 schema_version != v1.8,清空 org_node(新模型)");
            jdbc.update("DELETE FROM org_node");
            jdbc.update("INSERT OR REPLACE INTO meta(k,v) VALUES('schema_version','v1.8')");
        }

        // 4.1 架构类型表(org_tree):空时灌默认两条
        Long treeCount = jdbc.queryForObject("SELECT COUNT(*) FROM org_tree", Long.class);
        if (treeCount == null || treeCount == 0) {
            long now = System.currentTimeMillis();
            jdbc.update("INSERT OR IGNORE INTO org_tree(code,name,icon,description,sort_order,created_at,updated_at) " +
                        "VALUES('gov','国家架构','🏛️','政府、机构、行政区划层级',1,?,?)", now, now);
            jdbc.update("INSERT OR IGNORE INTO org_tree(code,name,icon,description,sort_order,created_at,updated_at) " +
                        "VALUES('person','个人架构','👤','人员职级层级',2,?,?)", now, now);
            log.info("[seed] org_tree 表为空,导入默认 2 个架构类型");
        }

        // 5. 排行榜
        Long catCount = rankingCatMapper.selectCount(null);
        if (catCount == 0) {
            log.info("[seed] ranking_category 表为空,导入种子维度和示例条目");
            runScript("db/seed-ranking.sql");
        }

        // 6. 默认管理员
        SysUser exists = userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, props.getSecurity().getDefaultAdmin().getUsername()));
        if (exists == null) {
            SysUser u = new SysUser();
            u.setUsername(props.getSecurity().getDefaultAdmin().getUsername());
            u.setPassword(BCrypt.hashpw(props.getSecurity().getDefaultAdmin().getPassword(), BCrypt.gensalt()));
            u.setDisplayName("超级管理员");
            u.setRole("admin");
            u.setCreatedAt(System.currentTimeMillis());
            userMapper.insert(u);
            log.info("[seed] 已创建默认管理员: {} / {}",
                    u.getUsername(), props.getSecurity().getDefaultAdmin().getPassword());
        }
    }

    /** 检查 org_node 表是否有新增字段,缺啥加啥(老库平滑升级) */
    private void migrateSchema() {
        try (Connection c = dataSource.getConnection()) {
            Set<String> cols = listColumns(c, "org_node");
            if (cols.isEmpty()) return; // 表不存在(罕见)

            addColumnIfMissing(c, cols, "org_node", "node_type",     "TEXT DEFAULT 'category'");
            addColumnIfMissing(c, cols, "org_node", "region_adcode", "TEXT");
            addColumnIfMissing(c, cols, "org_node", "link_url",      "TEXT");
            addColumnIfMissing(c, cols, "org_node", "icon",          "TEXT");
            addColumnIfMissing(c, cols, "org_node", "photo",         "TEXT");
            addColumnIfMissing(c, cols, "org_node", "birth_date",    "TEXT");
            addColumnIfMissing(c, cols, "org_node", "phone",         "TEXT");
            addColumnIfMissing(c, cols, "org_node", "email",         "TEXT");
            addColumnIfMissing(c, cols, "org_node", "address",       "TEXT");
            addColumnIfMissing(c, cols, "org_node", "purpose",       "TEXT");
            addColumnIfMissing(c, cols, "org_node", "unit_type",     "TEXT");
            addColumnIfMissing(c, cols, "org_node", "parent_dept",   "TEXT");
            addColumnIfMissing(c, cols, "org_node", "admin_level",   "TEXT");
            addColumnIfMissing(c, cols, "org_node", "jurisdiction",  "TEXT");
            addColumnIfMissing(c, cols, "org_node", "extra_json",    "TEXT DEFAULT '{}'");
            addColumnIfMissing(c, cols, "org_node", "fields_json",   "TEXT DEFAULT '[]'");
            addColumnIfMissing(c, cols, "org_node", "has_categories","INTEGER DEFAULT 0");
        } catch (Exception e) {
            log.warn("[migrate] org_node schema 迁移失败:{}", e.toString());
        }
    }

    private Set<String> listColumns(Connection c, String table) throws Exception {
        Set<String> cols = new HashSet<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) cols.add(rs.getString("name"));
        }
        return cols;
    }

    private void addColumnIfMissing(Connection c, Set<String> cols, String table,
                                    String col, String def) throws Exception {
        if (cols.contains(col)) return;
        try (Statement s = c.createStatement()) {
            s.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + col + " " + def);
            log.info("[migrate] {} 表新增列 {}", table, col);
        }
        cols.add(col);
    }

    private void runScript(String classpath) throws IOException {
        try (var conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(
                    conn,
                    new org.springframework.core.io.support.EncodedResource(
                            new ClassPathResource(classpath), StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IOException("执行脚本失败 " + classpath + " : " + e.getMessage(), e);
        }
    }

    private void ensureDbFile() {
        String dbPath = System.getProperty("CHINA_DATA_DB");
        if (dbPath == null) dbPath = System.getenv("CHINA_DATA_DB");
        if (dbPath == null) dbPath = "../data/china_data.db";
        File f = new File(dbPath);
        if (f.getParentFile() != null && !f.getParentFile().exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.getParentFile().mkdirs();
        }
    }
}
