-- 排行榜 种子维度(仅在 ranking_category 表为空时执行)
INSERT INTO ranking_category(code,name,icon,description,sort_order) VALUES
('hospital','医院','🏥','医疗机构综合实力评比',1),
('school','学校','🏫','大中小学教育水平排行',2),
('enterprise','企业','🏢','大型企业及上市公司排行',3),
('scenic','景区','🌄','旅游景区(5A/4A)和门票排行',4),
('ecology','生态','🌳','生态环境、绿化、空气质量综合得分',5);

-- 示例条目(全国榜,region_adcode 为空)
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,1,'北京协和医院',99.8,'分','中国医院综合排名第一,顶级三甲',NULL,1 FROM ranking_category WHERE code='hospital';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,2,'四川大学华西医院',99.2,'分','西南地区医疗中心',NULL,2 FROM ranking_category WHERE code='hospital';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,3,'中国人民解放军总医院(301)',98.7,'分','军队综合医院',NULL,3 FROM ranking_category WHERE code='hospital';

INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,1,'清华大学',100,'分','理工科顶尖,综合排名第一',NULL,1 FROM ranking_category WHERE code='school';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,2,'北京大学',99.5,'分','文理综合顶尖',NULL,2 FROM ranking_category WHERE code='school';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,3,'浙江大学',97.6,'分','综合实力位列前三',NULL,3 FROM ranking_category WHERE code='school';

INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,1,'国家电网',73000,'亿元','营业收入第一',NULL,1 FROM ranking_category WHERE code='enterprise';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,2,'中国石油',32639,'亿元','油气产业巨头',NULL,2 FROM ranking_category WHERE code='enterprise';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,3,'中国石化',31222,'亿元','化工炼油龙头',NULL,3 FROM ranking_category WHERE code='enterprise';

INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,1,'故宫博物院',9.9,'分','世界文化遗产,5A 景区',NULL,1 FROM ranking_category WHERE code='scenic';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,2,'九寨沟',9.8,'分','世界自然遗产',NULL,2 FROM ranking_category WHERE code='scenic';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,3,'张家界国家森林公园',9.7,'分','世界地质公园',NULL,3 FROM ranking_category WHERE code='scenic';

INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,1,'三江源国家公园',98.5,'分','长江、黄河、澜沧江源头生态保护',NULL,1 FROM ranking_category WHERE code='ecology';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,2,'大兴安岭',96.2,'分','原始森林覆盖率超 80%',NULL,2 FROM ranking_category WHERE code='ecology';
INSERT INTO ranking_item(category_id,region_adcode,rank_no,name,score,unit,description,link_adcode,sort_order)
SELECT id,NULL,3,'武夷山',95.5,'分','世界文化与自然双重遗产',NULL,3 FROM ranking_category WHERE code='ecology';
