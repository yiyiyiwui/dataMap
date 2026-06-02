-- ====================================================================
-- 架构种子数据(在 org_node 表空、或缺 entity 类型节点时自动重灌)
-- node_type:
--   category — 分类层级(可点击展开,但本身不是实体)
--   entity   — 具体实体(可关联 region_adcode、link_url、有"政府机构"子树)
-- ====================================================================

-- ===================== 国家架构 (gov) =====================
-- 第 1 层:中华人民共和国
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
VALUES('gov',NULL,'中华人民共和国','国家级',
       '中华人民共和国是统一的多民族单一制国家',
       'entity','100000','https://www.gov.cn/','🇨🇳',0,0,0);

-- 第 2 层:中央机构 + 省级行政区(都挂在中华人民共和国下)
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '中央人民政府(国务院)','国家最高行政机关',
       '中华人民共和国中央人民政府,即国务院,为国家最高行政机关',
       'category','🏛️',1,0,0 FROM org_node WHERE tree_type='gov' AND name='中华人民共和国';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '全国人民代表大会','国家最高权力机关',
       '国家立法机关',
       'category','🏛️',2,0,0 FROM org_node WHERE tree_type='gov' AND name='中华人民共和国';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '最高人民法院 / 最高人民检察院','司法机关','两高:国家最高审判机关与最高检察机关',
       'category','⚖️',3,0,0 FROM org_node WHERE tree_type='gov' AND name='中华人民共和国';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '省级行政区','省 / 直辖市 / 自治区 / 特别行政区',
       '省级是中央以下的第一级行政区,包括 23 个省、5 个自治区、4 个直辖市、2 个特别行政区',
       'category','🗺️',10,0,0 FROM org_node WHERE tree_type='gov' AND name='中华人民共和国';

-- 第 3 层:省级行政区下的 4 类分类
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '省','省级行政区(主体)','共 23 个省',
       'category','🏛️',1,0,0 FROM org_node WHERE tree_type='gov' AND name='省级行政区';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '直辖市','省级行政区(直辖)','共 4 个直辖市',
       'category','🏙️',2,0,0 FROM org_node WHERE tree_type='gov' AND name='省级行政区';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '自治区','省级行政区(自治)','共 5 个自治区',
       'category','🏔️',3,0,0 FROM org_node WHERE tree_type='gov' AND name='省级行政区';

INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '特别行政区','一国两制','共 2 个特别行政区',
       'category','🌏',4,0,0 FROM org_node WHERE tree_type='gov' AND name='省级行政区';


-- 第 4 层:具体 34 个省级行政区(entity)
-- == 省 ==
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '河北省','省','环京、雄安新区所在','entity','130000','http://www.hebei.gov.cn/','🏛️',1,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '山西省','省','煤炭大省','entity','140000','http://www.shanxi.gov.cn/','🏛️',2,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '辽宁省','省','东北重工业基地','entity','210000','http://www.ln.gov.cn/','🏛️',3,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '吉林省','省','长白山所在','entity','220000','http://www.jl.gov.cn/','🏛️',4,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '黑龙江省','省','中国最北省份','entity','230000','http://www.hlj.gov.cn/','🏛️',5,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '江苏省','省','GDP 第二','entity','320000','http://www.jiangsu.gov.cn/','🏛️',6,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '浙江省','省','民营经济发达','entity','330000','http://www.zj.gov.cn/','🏛️',7,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '安徽省','省','长三角一体化','entity','340000','http://www.ah.gov.cn/','🏛️',8,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '福建省','省','东南沿海','entity','350000','http://www.fujian.gov.cn/','🏛️',9,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '江西省','省','革命老区','entity','360000','http://www.jiangxi.gov.cn/','🏛️',10,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '山东省','省','黄河入海','entity','370000','http://www.shandong.gov.cn/','🏛️',11,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '河南省','省','中原腹地','entity','410000','https://www.henan.gov.cn/','🏛️',12,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '湖北省','省','长江中游','entity','420000','http://www.hubei.gov.cn/','🏛️',13,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '湖南省','省','鱼米之乡','entity','430000','http://www.hunan.gov.cn/','🏛️',14,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '广东省','省','GDP 第一大省','entity','440000','http://www.gd.gov.cn/','🏛️',15,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '海南省','省','自由贸易港','entity','460000','http://www.hainan.gov.cn/','🏛️',16,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '四川省','省','天府之国','entity','510000','http://www.sc.gov.cn/','🏛️',17,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '贵州省','省','喀斯特地貌','entity','520000','https://www.guizhou.gov.cn/','🏛️',18,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '云南省','省','彩云之南','entity','530000','http://www.yn.gov.cn/','🏛️',19,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '陕西省','省','十三朝古都','entity','610000','http://www.shaanxi.gov.cn/','🏛️',20,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '甘肃省','省','丝绸之路','entity','620000','http://www.gansu.gov.cn/','🏛️',21,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '青海省','省','三江之源','entity','630000','http://www.qinghai.gov.cn/','🏛️',22,0,0 FROM org_node WHERE tree_type='gov' AND name='省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '台湾省','省','宝岛','entity','710000',NULL,'🏛️',23,0,0 FROM org_node WHERE tree_type='gov' AND name='省';

-- == 直辖市 ==
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '北京市','直辖市','首都','entity','110000','https://www.beijing.gov.cn/','🏙️',1,0,0 FROM org_node WHERE tree_type='gov' AND name='直辖市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '天津市','直辖市','北方港口城市','entity','120000','https://www.tj.gov.cn/','🏙️',2,0,0 FROM org_node WHERE tree_type='gov' AND name='直辖市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '上海市','直辖市','长三角龙头','entity','310000','https://www.shanghai.gov.cn/','🏙️',3,0,0 FROM org_node WHERE tree_type='gov' AND name='直辖市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '重庆市','直辖市','西部直辖市','entity','500000','http://www.cq.gov.cn/','🏙️',4,0,0 FROM org_node WHERE tree_type='gov' AND name='直辖市';

-- == 自治区 ==
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '内蒙古自治区','自治区','北疆草原','entity','150000','http://www.nmg.gov.cn/','🏔️',1,0,0 FROM org_node WHERE tree_type='gov' AND name='自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '广西壮族自治区','自治区','少数民族聚居','entity','450000','http://www.gxzf.gov.cn/','🏔️',2,0,0 FROM org_node WHERE tree_type='gov' AND name='自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '西藏自治区','自治区','世界屋脊','entity','540000','http://www.xizang.gov.cn/','🏔️',3,0,0 FROM org_node WHERE tree_type='gov' AND name='自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '宁夏回族自治区','自治区','塞上江南','entity','640000','http://www.nx.gov.cn/','🏔️',4,0,0 FROM org_node WHERE tree_type='gov' AND name='自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '新疆维吾尔自治区','自治区','西部边陲','entity','650000','http://www.xinjiang.gov.cn/','🏔️',5,0,0 FROM org_node WHERE tree_type='gov' AND name='自治区';

-- == 特别行政区 ==
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '香港特别行政区','特别行政区','国际金融中心','entity','810000','https://www.gov.hk/','🌏',1,0,0 FROM org_node WHERE tree_type='gov' AND name='特别行政区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,link_url,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '澳门特别行政区','特别行政区','一国两制','entity','820000','https://www.gov.mo/','🌏',2,0,0 FROM org_node WHERE tree_type='gov' AND name='特别行政区';


-- ===================== 第 5 层:省份下属的 4 类机构分类 + 部门 =====================
-- 为节省篇幅,只对几个示例省份(新疆、北京、广东)写完整的机构分类 + 具体部门;
-- 其它省份在后台可"按此模板"自行补充。

-- ---------- 新疆维吾尔自治区 ----------
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '政府工作部门','省级政府组成部门',
       '具体执行行政职能的厅局,如教育厅、公安厅、财政厅等','category','🏛️',1,0,0
FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '派出机构','政府派出机构',
       '受政府委派,在特定区域或领域行使行政职能','category','🚓',2,0,0
FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '直属事业单位','直属事业单位',
       '提供公共服务的非营利性机构','category','🏥',3,0,0
FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '其他重要机构','重要机构',
       '党委、人大、政协、武装力量、群团组织等','category','⭐',4,0,0
FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区';

-- 新疆 政府工作部门 子节点
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'教育厅','厅级','entity','🎓',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'公安厅','厅级','entity','🚓',2,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'民政厅','厅级','entity','🤝',3,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'财政厅','厅级','entity','💰',4,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'人力资源和社会保障厅','厅级','entity','👥',5,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'自然资源厅','厅级','entity','🗺️',6,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'生态环境厅','厅级','entity','🌳',7,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'卫生健康委员会','厅级','entity','🏥',8,0,0;

-- 新疆 派出机构
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='派出机构' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'信访局','正厅级','entity','📨',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='派出机构' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'外事办公室','正厅级','entity','🌐',2,0,0;

-- 新疆 直属事业单位
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='直属事业单位' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'广播电视台','事业单位','entity','📺',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='直属事业单位' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'社会科学院','事业单位','entity','📚',2,0,0;

-- 新疆 其他重要机构
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='其他重要机构' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'党委','党组织','entity','🚩',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='其他重要机构' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'人大常委会','立法机关','entity','📜',2,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='其他重要机构' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')),
'政协','协商机构','entity','🤝',3,0,0;

-- ---------- 北京市 ----------
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '政府工作部门','省级政府组成部门','北京市政府组成部门','category','🏛️',1,0,0
FROM org_node WHERE tree_type='gov' AND name='北京市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '派出机构','政府派出机构','北京市政府派出机构','category','🚓',2,0,0
FROM org_node WHERE tree_type='gov' AND name='北京市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '直属事业单位','直属事业单位','北京市政府直属事业单位','category','🏥',3,0,0
FROM org_node WHERE tree_type='gov' AND name='北京市';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '其他重要机构','重要机构','党委、人大、政协等','category','⭐',4,0,0
FROM org_node WHERE tree_type='gov' AND name='北京市';

INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')),
'教育委员会','局级','entity','🎓',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')),
'公安局','局级','entity','🚓',2,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')),
'财政局','局级','entity','💰',3,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')),
'卫生健康委员会','局级','entity','🏥',4,0,0;

-- ---------- 广东省 ----------
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '政府工作部门','省级政府组成部门','广东省政府组成部门','category','🏛️',1,0,0
FROM org_node WHERE tree_type='gov' AND name='广东省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '派出机构','政府派出机构','广东省政府派出机构','category','🚓',2,0,0
FROM org_node WHERE tree_type='gov' AND name='广东省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '直属事业单位','直属事业单位','广东省政府直属事业单位','category','🏥',3,0,0
FROM org_node WHERE tree_type='gov' AND name='广东省';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov', id, '其他重要机构','重要机构','党委、人大、政协等','category','⭐',4,0,0
FROM org_node WHERE tree_type='gov' AND name='广东省';

INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='广东省')),
'教育厅','厅级','entity','🎓',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='广东省')),
'公安厅','厅级','entity','🚓',2,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='广东省')),
'财政厅','厅级','entity','💰',3,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='广东省')),
'科技厅','厅级','entity','🔬',4,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门' AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='广东省')),
'工业和信息化厅','厅级','entity','🏭',5,0,0;


-- ===================== 第 6 层:单位下的人员关系 =====================
-- 新疆教育厅 内部人员
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='教育厅'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区'))),
       '厅长','正厅级','主管全厅工作','entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='厅长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='教育厅'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')))),
       '副厅长(分管基础教育)','副厅级','分管基础教育、教师工作','entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='厅长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='教育厅'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')))),
       '副厅长(分管高教)','副厅级','分管高等教育、职业教育','entity','👤',2,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='厅长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='教育厅'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')))),
       '秘书长','正处级','负责日常文秘协调','entity','👤',3,0,0;

-- 新疆公安厅 内部人员
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='公安厅'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区'))),
       '厅长','正厅级','主持公安厅全面工作','entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='厅长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='公安厅'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')))),
       '副厅长(刑侦)','副厅级','分管刑侦、禁毒','entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='厅长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='公安厅'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='新疆维吾尔自治区')))),
       '副厅长(治安)','副厅级','分管治安、出入境','entity','👤',2,0,0;

-- 北京公安局 内部人员
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='公安局'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市'))),
       '局长','副部级','主持公安局全面工作','entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='局长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='公安局'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')))),
       '副局长(刑侦)','正厅级',NULL,'entity','👤',1,0,0;
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'gov',
       (SELECT id FROM org_node WHERE tree_type='gov' AND name='局长'
        AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='公安局'
                       AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='政府工作部门'
                                      AND parent_id=(SELECT id FROM org_node WHERE tree_type='gov' AND name='北京市')))),
       '秘书长','正处级',NULL,'entity','👤',2,0,0;


-- ============================================================
-- 个人架构 (person)
-- ============================================================
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
VALUES('person',NULL,'国务院总理','正国级','国务院最高行政首长','entity','👤',0,0,0);

-- 省级首长(分类)
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'省级首长','省部级正职','省 / 直辖市 / 自治区 主要负责人','category','👔',1,0,0
FROM org_node WHERE tree_type='person' AND name='国务院总理';

-- 省级首长分组
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'省长','省级行政首长','管辖全省行政事务','category','👨‍💼',1,0,0
FROM org_node WHERE tree_type='person' AND name='省级首长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'直辖市市长','省级行政首长','管辖全市行政事务','category','🧑‍💼',2,0,0
FROM org_node WHERE tree_type='person' AND name='省级首长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'自治区主席','省级行政首长','管辖自治区行政事务','category','🧑‍💼',3,0,0
FROM org_node WHERE tree_type='person' AND name='省级首长';

-- 省长(示例,以官方公告为准)
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'王伟中','广东省省长','示例数据,以官方公告为准','entity','440000','👤',1,0,0 FROM org_node WHERE tree_type='person' AND name='省长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'许昆林','江苏省省长','示例数据','entity','320000','👤',2,0,0 FROM org_node WHERE tree_type='person' AND name='省长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'王浩','浙江省省长','示例数据','entity','330000','👤',3,0,0 FROM org_node WHERE tree_type='person' AND name='省长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'周乃翔','山东省省长','示例数据','entity','370000','👤',4,0,0 FROM org_node WHERE tree_type='person' AND name='省长';

-- 直辖市市长
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'殷勇','北京市市长','示例数据','entity','110000','👤',1,0,0 FROM org_node WHERE tree_type='person' AND name='直辖市市长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'龚正','上海市市长','示例数据','entity','310000','👤',2,0,0 FROM org_node WHERE tree_type='person' AND name='直辖市市长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'胡衡华','重庆市市长','示例数据','entity','500000','👤',3,0,0 FROM org_node WHERE tree_type='person' AND name='直辖市市长';
INSERT INTO org_node(tree_type,parent_id,name,title,description,node_type,region_adcode,icon,sort_order,created_at,updated_at)
SELECT 'person',id,'张工','天津市市长','示例数据','entity','120000','👤',4,0,0 FROM org_node WHERE tree_type='person' AND name='直辖市市长';
