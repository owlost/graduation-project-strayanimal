/*
Navicat MySQL Data Transfer

Source Server         : root
Source Server Version : 50717
Source Host           : localhost:3306
Source Database       : stray_animal_platform

Target Server Type    : MYSQL
Target Server Version : 50717
File Encoding         : 65001

Date: 2025-09-12 10:32:49
*/

SET FOREIGN_KEY_CHECKS=0;

-- ----------------------------
-- Table structure for activity_check_in
-- ----------------------------
DROP TABLE IF EXISTS `activity_check_in`;
CREATE TABLE `activity_check_in` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `activity_id` int(11) NOT NULL,
  `check_in_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `check_in_type` enum('IN','OUT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  KEY `activity_id` (`activity_id`),
  CONSTRAINT `activity_check_in_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `activity_check_in_ibfk_2` FOREIGN KEY (`activity_id`) REFERENCES `group_activity` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Records volunteer check-ins for group activities';

-- ----------------------------
-- Records of activity_check_in
-- ----------------------------
INSERT INTO `activity_check_in` VALUES ('16', '437', '8', '2025-09-12 03:03:26', 'IN', 'Volunteer check-in, 220 meters from the activity location');

-- ----------------------------
-- Table structure for activity_signup
-- ----------------------------
DROP TABLE IF EXISTS `activity_signup`;
CREATE TABLE `activity_signup` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `activity_id` int(11) NOT NULL,
  `signup_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `status` enum('SIGNED_UP','CANCELLED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SIGNED_UP',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_activity` (`user_id`,`activity_id`),
  KEY `activity_id` (`activity_id`),
  CONSTRAINT `activity_signup_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `activity_signup_ibfk_2` FOREIGN KEY (`activity_id`) REFERENCES `group_activity` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=293 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Records volunteer signups for group activities';

-- ----------------------------
-- Records of activity_signup
-- ----------------------------
INSERT INTO `activity_signup` VALUES ('290', '437', '8', '2025-09-12 03:01:29', 'SIGNED_UP');
INSERT INTO `activity_signup` VALUES ('291', '437', '13', '2025-09-12 03:01:41', 'SIGNED_UP');
INSERT INTO `activity_signup` VALUES ('292', '437', '4', '2025-09-12 03:01:52', 'SIGNED_UP');

-- ----------------------------
-- Table structure for activity_type
-- ----------------------------
DROP TABLE IF EXISTS `activity_type`;
CREATE TABLE `activity_type` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for the activity type',
  `type_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'The name of the activity type (e.g., ADOPTION_EVENT)',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT 'Optional description of what this activity type entails',
  PRIMARY KEY (`id`),
  UNIQUE KEY `type_name` (`type_name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Lookup table for different types of group activities';

-- ----------------------------
-- Records of activity_type
-- ----------------------------
INSERT INTO `activity_type` VALUES ('1', 'ADOPTION_EVENT', 'Large-scale events where rescued animals are available for public adoption.');
INSERT INTO `activity_type` VALUES ('2', 'CHARITY_SALE', 'Events to sell goods to raise funds for animal welfare.');
INSERT INTO `activity_type` VALUES ('3', 'TNR_EVENT', 'Coordinated Trap-Neuter-Return activities in a specific area.');
INSERT INTO `activity_type` VALUES ('4', 'GROUP_RESCUE', 'Urgent, large-scale rescue operations requiring multiple volunteers.');
INSERT INTO `activity_type` VALUES ('5', 'SHELTER_HELP', 'Shelters continuous need for help');

-- ----------------------------
-- Table structure for comment
-- ----------------------------
DROP TABLE IF EXISTS `comment`;
CREATE TABLE `comment` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for the comment',
  `user_id` int(11) NOT NULL COMMENT 'ID of the user who posted the comment',
  `parent_type` enum('SOLO_RESCUE','GROUP_ACTIVITY') COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'The type of post this comment belongs to',
  `parent_id` int(11) NOT NULL COMMENT 'The ID of the solo_rescue or group_activity',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'The text content of the comment',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Timestamp when the comment was posted',
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `comment_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stores all user comments on rescue posts and activities';

-- ----------------------------
-- Records of comment
-- ----------------------------

-- ----------------------------
-- Table structure for group_activity
-- ----------------------------
DROP TABLE IF EXISTS `group_activity`;
CREATE TABLE `group_activity` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for the group activity',
  `activity_type_id` int(11) NOT NULL COMMENT 'ID for the type of activity, FK to activity_type table',
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Title of the activity',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT 'Detailed description of the activity',
  `start_time` datetime NOT NULL COMMENT 'Start date and time of the activity',
  `end_time` datetime NOT NULL COMMENT 'End date and time of the activity',
  `location_text` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Detailed textual address of the activity location',
  `longitude` double DEFAULT '0',
  `latitude` double DEFAULT '0',
  `total_slots` int(11) NOT NULL COMMENT 'Total available slots for volunteers',
  `available_slots` int(11) NOT NULL COMMENT 'Currently available slots (for Redis-based handling)',
  `status` enum('UPCOMING','IN_PROGRESS','COMPLETED','CANCELLED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'UPCOMING' COMMENT 'Current status of the activity',
  `creator_id` int(11) NOT NULL COMMENT 'ID of the user who created this activity (e.g., an Admin)',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `volunteer_hours_credit` decimal(4,1) NOT NULL DEFAULT '0.0' COMMENT 'Credit hours awarded for full participation in this activity',
  PRIMARY KEY (`id`),
  KEY `creator_id` (`creator_id`),
  KEY `activity_type_id` (`activity_type_id`),
  CONSTRAINT `group_activity_ibfk_1` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`),
  CONSTRAINT `group_activity_ibfk_2` FOREIGN KEY (`activity_type_id`) REFERENCES `activity_type` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stores info about planned events requiring multiple volunteers';

-- ----------------------------
-- Records of group_activity
-- ----------------------------
INSERT INTO `group_activity` VALUES ('1', '5', 'Summer Adoption Day', 'Join us for our biggest adoption event of the year! Many cats and dogs looking for forever homes.', '2025-08-25 11:00:00', '2025-08-27 16:00:00', 'glasgow thurso street', '-4.250169', '55.861155', '20', '19', 'IN_PROGRESS', '1', '2025-07-29 02:08:16', '2025-08-25 00:46:21', '10.0');
INSERT INTO `group_activity` VALUES ('2', '2', 'Charity Bake Sale for Animal Care1', 'Selling delicious homemade cakes and cookies to raise funds for medical supplies.', '2025-07-05 10:00:00', '2025-07-05 15:00:00', 'Buchanan Street Steps', '-4.2524', '55.8625', '20', '17', 'COMPLETED', '1', '2025-06-27 02:08:16', '2025-07-22 22:02:25', '2.0');
INSERT INTO `group_activity` VALUES ('3', '3', 'TNR Drive in Govan', 'A coordinated effort to humanely trap, neuter, and return feral cats in the Govan area.~~~~', '2025-08-01 09:00:00', '2025-08-03 18:00:00', 'Govan, Glasgow', '-4.307', '55.8654', '30', '29', 'COMPLETED', '2', '2025-06-27 02:08:16', '2025-07-31 11:22:44', '0.0');
INSERT INTO `group_activity` VALUES ('4', '1', 'Kelvingrove Park Puppy Picnic', 'A fun day out for volunteers and potential adopters to meet our puppies~~~', '2025-09-12 03:03:00', '2025-09-13 15:00:00', 'Kelvingrove Park, near the bandstand', '-4.2882', '55.8687', '25', '22', 'COMPLETED', '1', '2025-06-27 02:08:16', '2025-09-12 03:01:52', '0.0');
INSERT INTO `group_activity` VALUES ('5', '4', 'Emergency Rescue Coordination', 'Urgent help needed for a large-scale hoarding case discovered in the East End.', '2025-06-26 10:00:00', '2025-06-28 20:00:00', 'Dennistoun, Glasgow', '-4.2215', '55.8617', '40', '15', 'COMPLETED', '2', '2025-06-27 02:08:16', '2025-07-21 20:10:42', '0.0');
INSERT INTO `group_activity` VALUES ('6', '2', 'Spring Clean Charity Sale', 'Selling donated items to raise funds. A huge success!', '2025-08-29 09:00:00', '2025-08-30 15:00:00', 'Pollokshaws Burgh Hall', '-4.2501687', '55.861155', '15', '15', 'UPCOMING', '1', '2025-06-27 02:08:16', '2025-08-27 14:23:51', '0.0');
INSERT INTO `group_activity` VALUES ('7', '3', 'TNR Weekend in Partick !!!!!!!!!', 'Successfully neutered 35 cats in the Partick area over one weekend.', '2025-09-04 19:02:00', '2025-09-05 23:59:00', 'Partick, Glasgow', '-4.3024384', '55.8759936', '25', '0', 'UPCOMING', '2', '2025-06-27 02:08:16', '2025-09-03 19:00:58', '2.0');
INSERT INTO `group_activity` VALUES ('8', '1', 'Easter Adoption Event', 'Found homes for 22 animals. Thanks to all volunteers!', '2025-09-12 03:03:00', '2025-09-13 15:00:00', 'George Square', '-4.288924', '55.873499', '40', '29', 'COMPLETED', '1', '2025-06-27 02:08:16', '2025-09-12 03:01:29', '3.0');
INSERT INTO `group_activity` VALUES ('12', '2', '11111111', '11111111', '2025-08-29 22:00:00', '2025-08-30 22:00:00', '1', '-4.288924', '55.507446', '100', '98', 'UPCOMING', '1', '2025-07-22 22:19:01', '2025-08-27 14:22:05', '1.0');
INSERT INTO `group_activity` VALUES ('13', '1', 'TNR activity!', '22222', '2025-09-13 03:07:00', '2025-09-13 23:00:00', 'thurso street glasgow', '-4.288924', '55.8696763', '20', '15', 'UPCOMING', '1', '2025-07-31 12:55:09', '2025-09-12 03:01:40', '2.0');
INSERT INTO `group_activity` VALUES ('14', '4', 'help in park', 'rescue', '2025-09-12 23:00:00', '2025-09-13 23:00:00', 'partick', '-4.3087197', '55.8714897', '7', '7', 'UPCOMING', '1', '2025-09-12 03:16:44', '2025-09-12 03:16:44', '0.0');

-- ----------------------------
-- Table structure for group_activity_image
-- ----------------------------
DROP TABLE IF EXISTS `group_activity_image`;
CREATE TABLE `group_activity_image` (
  `activity_id` int(11) NOT NULL,
  `image_id` int(11) NOT NULL,
  PRIMARY KEY (`activity_id`,`image_id`),
  KEY `image_id` (`image_id`),
  CONSTRAINT `group_activity_image_ibfk_1` FOREIGN KEY (`activity_id`) REFERENCES `group_activity` (`id`),
  CONSTRAINT `group_activity_image_ibfk_2` FOREIGN KEY (`image_id`) REFERENCES `image` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Links group activities to their images';

-- ----------------------------
-- Records of group_activity_image
-- ----------------------------
INSERT INTO `group_activity_image` VALUES ('2', '33');
INSERT INTO `group_activity_image` VALUES ('5', '51');
INSERT INTO `group_activity_image` VALUES ('12', '75');
INSERT INTO `group_activity_image` VALUES ('12', '76');
INSERT INTO `group_activity_image` VALUES ('12', '77');
INSERT INTO `group_activity_image` VALUES ('12', '78');
INSERT INTO `group_activity_image` VALUES ('7', '113');
INSERT INTO `group_activity_image` VALUES ('7', '114');
INSERT INTO `group_activity_image` VALUES ('8', '115');
INSERT INTO `group_activity_image` VALUES ('6', '153');
INSERT INTO `group_activity_image` VALUES ('1', '154');
INSERT INTO `group_activity_image` VALUES ('4', '160');
INSERT INTO `group_activity_image` VALUES ('13', '162');
INSERT INTO `group_activity_image` VALUES ('14', '164');
INSERT INTO `group_activity_image` VALUES ('14', '165');

-- ----------------------------
-- Table structure for image
-- ----------------------------
DROP TABLE IF EXISTS `image`;
CREATE TABLE `image` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `image_url` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'URL to the actual image file',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `uploader_id` int(11) DEFAULT NULL COMMENT 'ID of the user who uploaded the image',
  PRIMARY KEY (`id`),
  KEY `uploader_id` (`uploader_id`),
  CONSTRAINT `image_ibfk_1` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=166 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Central table for storing information about all images';

-- ----------------------------
-- Records of image
-- ----------------------------
INSERT INTO `image` VALUES ('1', 'https://placekitten.com/800/600', '2025-06-27 02:08:16', '3');
INSERT INTO `image` VALUES ('2', 'https://placekitten.com/801/600', '2025-06-27 02:08:16', '4');
INSERT INTO `image` VALUES ('3', 'https://placekitten.com/800/601', '2025-06-27 02:08:16', '5');
INSERT INTO `image` VALUES ('4', 'https://placekitten.com/802/600', '2025-06-27 02:08:16', '13');
INSERT INTO `image` VALUES ('5', 'https://placekitten.com/800/602', '2025-06-27 02:08:16', '14');
INSERT INTO `image` VALUES ('6', 'https://placekitten.com/803/600', '2025-06-27 02:08:16', '15');
INSERT INTO `image` VALUES ('7', 'https://placedog.net/800/600', '2025-06-27 02:08:16', '6');
INSERT INTO `image` VALUES ('8', 'https://placedog.net/801/600', '2025-06-27 02:08:16', '7');
INSERT INTO `image` VALUES ('9', 'https://placedog.net/800/601', '2025-06-27 02:08:16', '8');
INSERT INTO `image` VALUES ('10', 'https://placedog.net/802/600', '2025-06-27 02:08:16', '16');
INSERT INTO `image` VALUES ('11', 'https://placedog.net/800/602', '2025-06-27 02:08:16', '17');
INSERT INTO `image` VALUES ('12', 'https://placedog.net/803/600', '2025-06-27 02:08:16', '18');
INSERT INTO `image` VALUES ('13', 'https://placekitten.com/804/600', '2025-06-27 02:08:16', '1');
INSERT INTO `image` VALUES ('14', 'https://placekitten.com/800/604', '2025-06-27 02:08:16', '1');
INSERT INTO `image` VALUES ('15', 'https://placekitten.com/805/600', '2025-06-27 02:08:16', '1');
INSERT INTO `image` VALUES ('16', 'https://placedog.net/804/600', '2025-06-27 02:08:16', '2');
INSERT INTO `image` VALUES ('17', 'https://placedog.net/800/604', '2025-06-27 02:08:16', '2');
INSERT INTO `image` VALUES ('18', 'https://placedog.net/805/600', '2025-06-27 02:08:16', '2');
INSERT INTO `image` VALUES ('19', 'https://placekitten.com/806/600', '2025-06-27 02:08:16', '9');
INSERT INTO `image` VALUES ('20', 'https://placekitten.com/800/606', '2025-06-27 02:08:16', '11');
INSERT INTO `image` VALUES ('21', 'https://placekitten.com/807/600', '2025-06-27 02:08:16', '12');
INSERT INTO `image` VALUES ('22', 'https://placedog.net/806/600', '2025-06-27 02:08:16', '3');
INSERT INTO `image` VALUES ('23', 'https://placedog.net/800/606', '2025-06-27 02:08:16', '4');
INSERT INTO `image` VALUES ('24', 'https://placedog.net/807/600', '2025-06-27 02:08:16', '5');
INSERT INTO `image` VALUES ('25', 'https://placekitten.com/808/600', '2025-06-27 02:08:16', '13');
INSERT INTO `image` VALUES ('26', 'https://placekitten.com/800/608', '2025-06-27 02:08:16', '14');
INSERT INTO `image` VALUES ('27', 'https://placekitten.com/809/600', '2025-06-27 02:08:16', '15');
INSERT INTO `image` VALUES ('28', 'https://placedog.net/808/600', '2025-06-27 02:08:16', '16');
INSERT INTO `image` VALUES ('29', 'https://placedog.net/800/608', '2025-06-27 02:08:16', '17');
INSERT INTO `image` VALUES ('30', 'https://placedog.net/809/600', '2025-06-27 02:08:16', '18');
INSERT INTO `image` VALUES ('31', '/upload/aa50cc11-cd27-41f7-ab50-31e6265c653a_psc.jpg', '2025-07-17 18:06:57', null);
INSERT INTO `image` VALUES ('32', '/upload/3e329e99-1659-4d19-a439-75f77b238ced_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 18:13:40', null);
INSERT INTO `image` VALUES ('33', '/upload/7cff7929-c7bb-45db-8ece-d04e0138cec9_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 18:14:06', null);
INSERT INTO `image` VALUES ('34', '/upload/421d513b-30c0-40c3-926e-54d1e6113556_psc.jpg', '2025-07-17 18:14:25', null);
INSERT INTO `image` VALUES ('35', '/upload/b43acd8e-711a-4d6b-abc4-06ec4a601644_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 19:24:23', null);
INSERT INTO `image` VALUES ('36', '/upload/da7135dc-5725-4658-b076-0e8c33fa91d8_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 19:32:28', null);
INSERT INTO `image` VALUES ('37', '/upload/91e27ef7-d651-4597-853e-d760a28ba673_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 19:40:16', null);
INSERT INTO `image` VALUES ('38', '/upload/17038a8a-8898-4728-afae-3f975c065419_psc.jpg', '2025-07-17 19:42:45', null);
INSERT INTO `image` VALUES ('39', '/upload/973374c2-5369-4b55-8217-48d6025bd780_Snipaste_2025-04-17_02-27-52.png', '2025-07-17 19:43:06', null);
INSERT INTO `image` VALUES ('40', '/upload/c1b517b8-2c00-4f71-9aa2-5c131fdd28ea_psc.jpg', '2025-07-20 00:53:20', null);
INSERT INTO `image` VALUES ('41', '/upload/6b2c8be0-8735-4689-b8b9-fa2b432de09c_psc.jpg', '2025-07-20 01:05:10', null);
INSERT INTO `image` VALUES ('42', '/upload/22df9308-7e36-4d3d-b4a6-d55b8d7d8b75_psc.jpg', '2025-07-20 01:07:11', null);
INSERT INTO `image` VALUES ('43', '/upload/7a70cfad-fd0e-4c9a-b03a-516d3d8544ea_psc.jpg', '2025-07-20 01:10:04', null);
INSERT INTO `image` VALUES ('44', '/upload/5d42ade8-fc49-4481-bd4b-0cbdaed9b283_psc.jpg', '2025-07-20 01:19:32', null);
INSERT INTO `image` VALUES ('45', '/upload/96ee730b-63d6-4254-bf47-882b5b6251df_psc.jpg', '2025-07-20 01:32:00', null);
INSERT INTO `image` VALUES ('46', '/upload/015757bd-f189-4aa1-8c66-a605263508aa_psc.jpg', '2025-07-20 01:33:56', null);
INSERT INTO `image` VALUES ('47', '/upload/c7b5354b-71bb-4ce7-8103-58d939bcc208_Snipaste_2025-04-17_02-27-52.png', '2025-07-21 18:22:09', null);
INSERT INTO `image` VALUES ('48', '/upload/06eccf81-6402-44b8-ad9a-42f8b3f38828_微信图片_20250424100953.jpg', '2025-07-21 20:02:10', null);
INSERT INTO `image` VALUES ('49', '/upload/e67228e8-14d9-405a-8ee9-6467dfb9e795_微信图片_20250424100953.jpg', '2025-07-21 20:02:39', null);
INSERT INTO `image` VALUES ('50', '/upload/c68fdc49-7888-4ed2-8942-d867b7a09fc0_微信图片_20250424100953.jpg', '2025-07-21 20:10:40', null);
INSERT INTO `image` VALUES ('51', '/upload/32eeed9d-b3c6-4230-95ca-8f0f06e3d08e_008v0eKpgy1i2vzudix7pj318g1n94qp.jpg', '2025-07-21 20:12:26', null);
INSERT INTO `image` VALUES ('52', '/upload/df25e9e7-4ee1-4952-8572-9b0001b17743_0072Xmbfgy1h3jtiuikblj30gg0lfq6t.jpg', '2025-07-21 20:15:36', null);
INSERT INTO `image` VALUES ('53', '/upload/f5ace1fd-10d4-47ee-a869-dc00a0c7f074_Snipaste_2025-06-25_19-34-43.png', '2025-07-22 21:58:36', null);
INSERT INTO `image` VALUES ('54', '/upload/a54cae26-294b-4e4b-b453-41eeae930988_哈尔.jpg', '2025-07-22 21:58:46', null);
INSERT INTO `image` VALUES ('55', '/upload/7bdec8d4-98fc-493c-96c5-dc99dc135e35_p2898542915.jpg', '2025-07-22 21:59:56', null);
INSERT INTO `image` VALUES ('56', '/upload/07b35866-7a9a-4991-aba7-cac987a79916_p2287521109.jpg', '2025-07-22 22:00:16', null);
INSERT INTO `image` VALUES ('57', '/upload/b47942c7-6dd7-404d-96a5-06b6413973a4_魔兔不是真的那我就是假的_1_木多多_来自小红书网页版.jpg', '2025-07-22 22:01:08', null);
INSERT INTO `image` VALUES ('58', '/upload/ced5566c-536a-4d51-ad6c-b2985167afaa_炎热 看看雪景吧_1_LivZ包包_来自小红书网页版.jpg', '2025-07-22 22:04:41', null);
INSERT INTO `image` VALUES ('59', '/upload/b8faf6e0-a217-481a-b99b-be0439261d73_炎热 看看雪景吧_1_LivZ包包_来自小红书网页版.jpg', '2025-07-22 22:05:28', null);
INSERT INTO `image` VALUES ('60', '/upload/a3214301-0a34-4934-9c50-b2eb18ac5d4a_炎热 看看雪景吧_1_LivZ包包_来自小红书网页版.jpg', '2025-07-22 22:06:30', null);
INSERT INTO `image` VALUES ('61', '/upload/bd3e4d56-ddc4-4a06-9918-e2a6f768415a_炎热 看看雪景吧_1_LivZ包包_来自小红书网页版.jpg', '2025-07-22 22:15:13', null);
INSERT INTO `image` VALUES ('62', '/upload/b0c6b3d0-f3cf-4b30-9f74-4cd76b479251_IMG_20170805_105641-01.jpeg', '2025-07-22 22:18:42', null);
INSERT INTO `image` VALUES ('63', '/upload/e853bda8-8f70-4264-a34f-a5fd77e48fb5_IMG_20190622_163356.jpg', '2025-07-22 22:23:11', null);
INSERT INTO `image` VALUES ('64', '/upload/b3a1efd2-b34a-4e4a-9d7d-488a616c8fd8_IMG_20170805_193939-01.jpeg', '2025-07-22 22:24:11', null);
INSERT INTO `image` VALUES ('65', '/upload/33a983e5-9f31-497b-b087-99f3cf1c414e_IMG_20170807_090030.jpg', '2025-07-22 22:25:12', null);
INSERT INTO `image` VALUES ('66', '/upload/db9af43d-0593-401a-9f79-19554b2fd466_IMG_20170805_193939-01.jpeg', '2025-07-22 22:28:15', null);
INSERT INTO `image` VALUES ('67', '/upload/c1b3e2bc-ba51-44eb-8e65-920758055f9d_IMG_20211015_162407.jpg', '2025-07-22 22:29:27', null);
INSERT INTO `image` VALUES ('68', '/upload/37f34a15-f064-430e-ae6c-4d88ba481738_IMG_20211015_183256.jpg', '2025-07-22 22:32:53', null);
INSERT INTO `image` VALUES ('69', '/upload/e5a0c5f8-3738-400c-ac38-77e1bd11c586_IMG_20211015_223650.jpg', '2025-07-22 22:36:49', null);
INSERT INTO `image` VALUES ('70', '/upload/62bd0d41-8845-4cfb-ba7b-426b778b1ce6_IMG_20211018_163940.jpg', '2025-07-22 22:44:21', null);
INSERT INTO `image` VALUES ('71', '/upload/477a82f7-6c52-4505-b232-0d32c7ae6518_IMG_20211016_113748.jpg', '2025-07-22 22:53:43', null);
INSERT INTO `image` VALUES ('72', '/upload/7d2461da-af1d-4fb8-bcbe-3f901375f8a1_IMG_20211016_114642.jpg', '2025-07-22 22:55:21', null);
INSERT INTO `image` VALUES ('73', '/upload/59d26212-b4cd-47ca-8ed9-128a6988d6ba_IMG_20211016_113748.jpg', '2025-07-22 22:56:37', null);
INSERT INTO `image` VALUES ('74', '/upload/e959fce7-6f5e-46a9-a5c3-1440dd2b269d_IMG_20211016_113748.jpg', '2025-07-22 23:03:33', null);
INSERT INTO `image` VALUES ('75', '/upload/f522e848-1bca-4ac4-a880-298366a96273_IMG_20211016_114642.jpg', '2025-07-22 23:21:47', null);
INSERT INTO `image` VALUES ('76', '/upload/4bfa6f7e-0999-46a0-bfef-6f637ee7078d_IMG_20211017_112621.jpg', '2025-07-22 23:23:00', null);
INSERT INTO `image` VALUES ('77', '/upload/d4f998ca-cc46-4143-a593-ef9c42c1d7e6_IMG_20211018_182326.jpg', '2025-07-22 23:35:38', null);
INSERT INTO `image` VALUES ('78', '/upload/d205ae72-659e-464b-a02d-07f485a96cd1_IMG_20211017_180140.jpg', '2025-07-23 00:34:57', null);
INSERT INTO `image` VALUES ('79', '/upload/1fb13952-b555-49a5-8e55-dba841a7da70_006PYXIPly1gcrbyq3y7wj30no13d7bg.jpg', '2025-07-31 12:44:55', null);
INSERT INTO `image` VALUES ('80', '/upload/35f0d3a8-1e10-48b3-93ce-79aeb8e19323_006PYXIPly1gcrbyq3y7wj30no13d7bg.jpg', '2025-07-31 12:46:50', null);
INSERT INTO `image` VALUES ('81', '/upload/680178a0-3180-42f1-9d63-33a8e0a8546e_微信图片_20250811231757_5.jpg', '2025-08-11 23:47:16', null);
INSERT INTO `image` VALUES ('82', '/upload/077a7001-3cbb-4af2-b950-7f7305b76a2e_微信图片_2025-08-11_234948_704.jpg', '2025-08-11 23:50:46', null);
INSERT INTO `image` VALUES ('83', '/upload/577ed97d-0eeb-46da-9c42-2c0974860714_微信图片_2025-08-11_234954_434.jpg', '2025-08-11 23:50:51', null);
INSERT INTO `image` VALUES ('84', '/upload/dd6a2787-a0bd-4b12-ace3-83cc7a3db033_微信图片_2025-08-11_234948_704.jpg', '2025-08-12 00:12:48', null);
INSERT INTO `image` VALUES ('85', '/upload/84336b2c-481d-4133-b7a0-dfe89fd50938_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 00:12:52', null);
INSERT INTO `image` VALUES ('86', '/upload/79bf0fd6-e1b0-4baf-a571-6facc3d9f021_微信图片_2025-08-11_234957_611.jpg', '2025-08-12 00:12:56', null);
INSERT INTO `image` VALUES ('87', '/upload/773e92a6-8108-4d4f-9d6f-52b88d8eb87c_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 00:24:39', null);
INSERT INTO `image` VALUES ('88', '/upload/f316e071-6e7d-41aa-8a11-4fb086d11c24_微信图片_2025-08-11_234948_704.jpg', '2025-08-12 00:24:45', null);
INSERT INTO `image` VALUES ('89', '/upload/b966d314-f382-418f-b0e8-28277e903fcb_微信图片_2025-08-11_234957_611.jpg', '2025-08-12 00:24:49', null);
INSERT INTO `image` VALUES ('90', '/upload/e2c0102a-b680-4c8f-9782-23bf4b5d7cac_微信图片_20250812002536_5.jpg', '2025-08-12 00:25:46', null);
INSERT INTO `image` VALUES ('91', '/upload/2addec01-10bc-4e31-8300-cf4b2142c4a7_微信图片_2025-08-11_234957_611.jpg', '2025-08-12 00:25:51', null);
INSERT INTO `image` VALUES ('92', '/upload/968cd317-e3a2-4917-9018-92bba7161e8e_微信图片_20250812002536_5.jpg', '2025-08-12 00:29:34', null);
INSERT INTO `image` VALUES ('93', '/upload/b796a09e-2639-45e1-9e60-eb8fe929f746_微信图片_2025-08-11_234948_704.jpg', '2025-08-12 00:29:38', null);
INSERT INTO `image` VALUES ('94', '/upload/c4beac67-be2a-45fc-94de-1790eb478a28_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 16:44:05', null);
INSERT INTO `image` VALUES ('95', '/upload/a6d690eb-0478-419c-9a41-f5601193113a_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 16:53:12', null);
INSERT INTO `image` VALUES ('96', '/upload/ab7e07e3-4221-4cfd-8b22-f628f2cc5278_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 17:06:04', null);
INSERT INTO `image` VALUES ('97', '/upload/8db66434-cfcc-4591-9353-44951e019125_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 20:56:35', null);
INSERT INTO `image` VALUES ('98', '/upload/3308c9a2-8e95-42dd-8d0c-c244be59e386_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:04:48', null);
INSERT INTO `image` VALUES ('99', '/upload/52512a6a-fbdb-4d66-b31c-4e8fc5cffb2a_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:09:03', null);
INSERT INTO `image` VALUES ('100', '/upload/a4debba5-0bbd-45a6-8d5d-318a416d3256_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:13:00', null);
INSERT INTO `image` VALUES ('101', '/upload/f846e3ac-30b7-4af2-8680-c46a0bb3d2d9_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:16:42', null);
INSERT INTO `image` VALUES ('102', '/upload/051631ef-9822-4975-b8b5-798d574a7b17_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:21:24', null);
INSERT INTO `image` VALUES ('103', '/upload/db8fe203-a644-4b58-a3dd-b08965a63f0a_Snipaste_2025-07-25_13-11-20.png', '2025-08-12 21:22:23', null);
INSERT INTO `image` VALUES ('104', '/upload/66aa4076-4bf4-49d5-9892-eecf8a9beac0_erdiagram-2025-07-22-005018.png', '2025-08-12 21:24:43', null);
INSERT INTO `image` VALUES ('105', '/upload/d831a313-4e13-4783-8c27-50c77063dc46_微信图片_2025-08-11_234954_434.jpg', '2025-08-12 21:25:07', null);
INSERT INTO `image` VALUES ('106', '/upload/2762d071-9b1e-44d7-9c85-a6ace4211287_testtdoggg.jpg', '2025-08-12 21:25:41', null);
INSERT INTO `image` VALUES ('107', '/upload/ec91625a-7da1-4759-942f-6f8ad15aaa52_testtdoggg.jpg', '2025-08-12 21:28:14', null);
INSERT INTO `image` VALUES ('108', '/upload/a410e965-afd8-4782-b3ef-3b1bac15a09c_微信图片_20250812011159_12.jpg', '2025-08-12 21:33:24', null);
INSERT INTO `image` VALUES ('109', '/upload/3121a0f6-b3b4-4b8e-b299-2994920ee83b_testtdoggg.jpg', '2025-08-12 21:33:38', null);
INSERT INTO `image` VALUES ('110', '/upload/96277c59-0c7d-4935-8d7f-b825c797dbdd_微信图片_20250812011159_12.jpg', '2025-08-13 16:16:29', null);
INSERT INTO `image` VALUES ('111', '/upload/4136eca8-1702-4f28-9c0a-8060c484e561_testtdoggg.jpg', '2025-08-13 16:34:02', null);
INSERT INTO `image` VALUES ('112', '/upload/8d233b17-f3e0-4c4e-b57b-f05a6793a74e_psc (6).jpg', '2025-08-13 23:28:41', null);
INSERT INTO `image` VALUES ('113', '/upload/82b68041-4693-4e8e-986a-e76c6e1accfc_jj1.jpg', '2025-08-13 23:29:45', null);
INSERT INTO `image` VALUES ('114', '/upload/d2f4e5a3-c9a7-4438-8171-c9daa06f95ab.jpg', '2025-08-13 23:51:07', null);
INSERT INTO `image` VALUES ('115', '/upload/5f866e6f-611b-48de-b058-859e6b028ed9.jpg', '2025-08-13 23:52:48', null);
INSERT INTO `image` VALUES ('116', '/upload/5d54e6ad-7dcd-46a6-913e-a809c4388904.jpg', '2025-08-13 23:56:39', null);
INSERT INTO `image` VALUES ('117', '/upload/c193661b-6190-4b8d-868d-52a0c3dc856f.jpg', '2025-08-14 00:44:49', null);
INSERT INTO `image` VALUES ('118', '/upload/61b7962c-6846-40f2-bbe9-b791e912d92c.jpg', '2025-08-14 00:51:46', null);
INSERT INTO `image` VALUES ('119', '/upload/072d3e35-a706-4322-bbe5-ef1491616766.jpg', '2025-08-14 00:57:25', null);
INSERT INTO `image` VALUES ('120', '/upload/99d73e3f-8061-4279-97bc-94741b5f9b15.jpg', '2025-08-14 09:18:38', null);
INSERT INTO `image` VALUES ('121', '/upload/f7375ac8-ec78-4971-b38e-728f7fac9f7f.jpg', '2025-08-15 01:17:44', null);
INSERT INTO `image` VALUES ('122', '/upload/383a3815-21fb-45f5-b734-1513b3e259bb.jpg', '2025-08-17 00:00:22', null);
INSERT INTO `image` VALUES ('123', '/upload/a321ef82-af24-4227-a43a-5fdf64366c56.jpg', '2025-08-17 01:23:29', null);
INSERT INTO `image` VALUES ('124', '/upload/829169f7-855d-4908-9722-271e9e98ce5b.jpg', '2025-08-17 02:31:19', null);
INSERT INTO `image` VALUES ('125', '/upload/d672ae50-08a5-47ec-a1a8-b1ea4d3e599c.jpg', '2025-08-17 02:45:51', null);
INSERT INTO `image` VALUES ('126', '/upload/d7e5b8d9-3652-42db-9012-d4dfd8da4de1.jpg', '2025-08-18 11:41:44', null);
INSERT INTO `image` VALUES ('127', '/upload/abbebd17-dc22-48af-a320-c611ddeeb693.jpg', '2025-08-19 20:57:33', null);
INSERT INTO `image` VALUES ('128', '/upload/54eb29e7-148c-4221-b115-93f909278cb5.jpg', '2025-08-22 23:12:44', null);
INSERT INTO `image` VALUES ('129', '/upload/bb2cefb7-399e-42d6-b58b-53c8e734486b.jpg', '2025-08-23 00:06:30', null);
INSERT INTO `image` VALUES ('130', '/upload/85549655-1563-4c1e-957a-367cefc6a876.jpg', '2025-08-23 00:45:10', null);
INSERT INTO `image` VALUES ('131', '/upload/430ed4af-2f8b-4a96-870f-bc149b143fa7.jpg', '2025-08-23 01:16:47', null);
INSERT INTO `image` VALUES ('132', '/upload/8e9a8a01-4652-456e-bb84-ff282f2d79c5.jpg', '2025-08-23 21:48:55', null);
INSERT INTO `image` VALUES ('133', '/upload/c2477fe7-9db3-44af-bba5-ca3ed2100b63.jpg', '2025-08-23 21:52:54', null);
INSERT INTO `image` VALUES ('134', '/upload/8dba6152-0817-45cd-8a19-dbe242685f6a.jpg', '2025-08-23 22:05:50', null);
INSERT INTO `image` VALUES ('135', '/upload/e90d413a-b697-4f6b-816c-a73282796e78.jpg', '2025-08-23 22:07:44', null);
INSERT INTO `image` VALUES ('136', '/upload/34e81f2e-3239-4b6f-88c5-b15a175c0929.jpg', '2025-08-23 22:20:08', null);
INSERT INTO `image` VALUES ('137', '/upload/7f39220d-544c-4517-8ee3-061838da3d1d.jpg', '2025-08-24 00:55:03', null);
INSERT INTO `image` VALUES ('138', '/upload/9d315a73-01de-4352-a93b-6bb304ceafb2.jpg', '2025-08-24 01:01:49', null);
INSERT INTO `image` VALUES ('139', '/upload/67b7ec19-7ce9-4360-ad45-dd4a5a32dbe5.jpg', '2025-08-24 01:08:13', null);
INSERT INTO `image` VALUES ('140', '/upload/72a50ed7-ce2f-4a6f-a593-c414055c4c4f.jpg', '2025-08-24 01:14:50', null);
INSERT INTO `image` VALUES ('141', '/upload/cddff504-7a08-4d09-abaf-393d3716d2b4.jpg', '2025-08-24 01:21:11', null);
INSERT INTO `image` VALUES ('142', '/upload/4fc51d54-485b-4eac-8c22-ff41d666dcbb.jpg', '2025-08-24 01:22:07', null);
INSERT INTO `image` VALUES ('143', '/upload/7a092e7a-0ee1-4f68-a27e-a93d15cbf420.jpg', '2025-08-24 01:22:22', null);
INSERT INTO `image` VALUES ('144', '/upload/0f985108-5715-4167-b61a-399c216f9bd4.jpg', '2025-08-24 01:25:38', null);
INSERT INTO `image` VALUES ('145', '/upload/48130f4f-62b7-414b-9a19-f15b38909e03.jpg', '2025-08-24 01:26:25', null);
INSERT INTO `image` VALUES ('146', '/upload/23fe9427-1c98-409b-8d32-71c71b51983d.jpg', '2025-08-24 01:28:43', null);
INSERT INTO `image` VALUES ('147', '/upload/4a913fd5-4b8a-455d-9fc1-0987310d4566.jpg', '2025-08-24 01:31:00', null);
INSERT INTO `image` VALUES ('148', '/upload/c8c664cc-3834-402d-a250-106cf404be44.jpg', '2025-08-24 01:34:32', null);
INSERT INTO `image` VALUES ('149', '/upload/833ef50d-0110-449f-bd7f-08809168301a.jpg', '2025-08-24 01:41:18', null);
INSERT INTO `image` VALUES ('150', '/upload/8772bc9d-cc7e-4a80-9c39-ef6e233128d1.jpg', '2025-08-24 15:24:30', null);
INSERT INTO `image` VALUES ('151', '/upload/2d259f8c-d62d-4cc0-acd1-27a549e88138.jpg', '2025-08-24 15:25:33', null);
INSERT INTO `image` VALUES ('152', '/upload/8a8630b3-3901-4ee4-bcc8-7939765f2022.jpg', '2025-08-24 15:28:11', null);
INSERT INTO `image` VALUES ('153', '/upload/acb21b48-cf50-4911-92c2-682ac514fa64.jpg', '2025-08-27 14:28:28', null);
INSERT INTO `image` VALUES ('154', '/upload/d7053860-7e29-41e3-85ed-bb05d9f87796.jpg', '2025-08-27 14:29:30', null);
INSERT INTO `image` VALUES ('155', '/upload/76bdb72b-0963-4705-9eda-30593dd228aa.png', '2025-09-03 19:50:08', null);
INSERT INTO `image` VALUES ('156', '/upload/040d2c78-dc96-4af5-a0ff-1ae66372ad3e.png', '2025-09-03 19:57:21', null);
INSERT INTO `image` VALUES ('157', '/upload/fd58b0ef-c0a3-41a0-99b9-639a24c96bf6.jpg', '2025-09-03 19:57:41', null);
INSERT INTO `image` VALUES ('158', '/upload/6cc19bd8-1b82-45e2-b978-87a0a470d22c.pptx', '2025-09-03 22:46:29', null);
INSERT INTO `image` VALUES ('159', '/upload/850f4b40-f602-458d-a073-65d048e3c2a6.png', '2025-09-04 01:53:21', null);
INSERT INTO `image` VALUES ('160', '/upload/2bfd3e05-fe73-470a-83c2-74d89e4cc76a.png', '2025-09-04 01:58:02', null);
INSERT INTO `image` VALUES ('161', '/upload/83260089-6180-43bc-b7b7-301f06181b2c.jpg', '2025-09-04 02:03:27', null);
INSERT INTO `image` VALUES ('162', '/upload/aa5252c4-bb9b-4ab5-b85a-49d9d55c0686.jpg', '2025-09-04 02:03:45', null);
INSERT INTO `image` VALUES ('163', '/upload/163a97b1-34ee-4784-a44a-f92596e04780.jpg', '2025-09-12 03:04:36', null);
INSERT INTO `image` VALUES ('164', '/upload/603638e6-f94b-4a48-8d4d-84c4e93ae0b0.jpg', '2025-09-12 03:16:34', null);
INSERT INTO `image` VALUES ('165', '/upload/d3b3bd42-e42a-4a87-8dd0-e3f716e3fb45.jpg', '2025-09-12 03:16:41', null);

-- ----------------------------
-- Table structure for solo_rescue
-- ----------------------------
DROP TABLE IF EXISTS `solo_rescue`;
CREATE TABLE `solo_rescue` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for the solo rescue post',
  `poster_id` int(11) NOT NULL COMMENT 'ID of the user who posted the rescue request',
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Title of the rescue post',
  `description` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Detailed description of the rescue situation',
  `location_text` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Detailed textual address where the animal was found',
  `longitude` double(9,6) NOT NULL,
  `latitude` double(9,6) NOT NULL,
  `contact_info` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Contact information for the poster',
  `status` enum('PENDING','IN_PROGRESS','COMPLETED','CANCELLED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'Current status of the rescue effort',
  `assigned_volunteer_id` int(11) DEFAULT NULL COMMENT 'ID of the single volunteer assigned to this rescue',
  `post_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `claim_time` datetime DEFAULT NULL COMMENT 'Timestamp when claimed by a volunteer',
  `complete_time` datetime DEFAULT NULL COMMENT 'Timestamp when marked as complete',
  `ai_analysis_result` text COLLATE utf8mb4_unicode_ci,
  `emergency_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `animal_species` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `poster_id` (`poster_id`),
  KEY `assigned_volunteer_id` (`assigned_volunteer_id`),
  CONSTRAINT `solo_rescue_ibfk_1` FOREIGN KEY (`poster_id`) REFERENCES `user` (`id`),
  CONSTRAINT `solo_rescue_ibfk_2` FOREIGN KEY (`assigned_volunteer_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stores user-posted requests for single-volunteer rescues';

-- ----------------------------
-- Records of solo_rescue
-- ----------------------------

-- ----------------------------
-- Table structure for solo_rescue_image
-- ----------------------------
DROP TABLE IF EXISTS `solo_rescue_image`;
CREATE TABLE `solo_rescue_image` (
  `rescue_id` int(11) NOT NULL,
  `image_id` int(11) NOT NULL,
  PRIMARY KEY (`rescue_id`,`image_id`),
  KEY `image_id` (`image_id`),
  CONSTRAINT `solo_rescue_image_ibfk_1` FOREIGN KEY (`rescue_id`) REFERENCES `solo_rescue` (`id`),
  CONSTRAINT `solo_rescue_image_ibfk_2` FOREIGN KEY (`image_id`) REFERENCES `image` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Links solo rescue posts to their images';

-- ----------------------------
-- Records of solo_rescue_image
-- ----------------------------

-- ----------------------------
-- Table structure for solo_rescue_update
-- ----------------------------
DROP TABLE IF EXISTS `solo_rescue_update`;
CREATE TABLE `solo_rescue_update` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `rescue_id` int(11) NOT NULL COMMENT 'ID of the solo_rescue being updated',
  `updater_id` int(11) NOT NULL COMMENT 'ID of the user who made the update',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `description` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Detailed description of the update/progress',
  PRIMARY KEY (`id`),
  KEY `rescue_id` (`rescue_id`),
  KEY `updater_id` (`updater_id`),
  CONSTRAINT `solo_rescue_update_ibfk_1` FOREIGN KEY (`rescue_id`) REFERENCES `solo_rescue` (`id`),
  CONSTRAINT `solo_rescue_update_ibfk_2` FOREIGN KEY (`updater_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Records progress updates for solo rescue posts';

-- ----------------------------
-- Records of solo_rescue_update
-- ----------------------------

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `phone_number` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `login_method` enum('PHONE','EMAIL','USERNAME_PASSWORD') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PHONE',
  `avatar_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` enum('REGULAR_USER','VOLUNTEER','ADMIN') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'REGULAR_USER',
  `status` enum('ACTIVE','INACTIVE','BLOCKED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `registration_date` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `last_login_time` datetime DEFAULT NULL,
  `last_known_latitude` double(9,6) DEFAULT NULL,
  `last_known_longitude` double(9,6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `phone_number` (`phone_number`)
) ENGINE=InnoDB AUTO_INCREMENT=438 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stores all user accounts and their basic information';

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES ('1', 'admin_chloe', '', 'chloe.admin@platform.com', '07700900001', 'USERNAME_PASSWORD', null, 'ADMIN', 'ACTIVE', '2025-06-27 02:08:16', null, '55.861000', '-4.250000');
INSERT INTO `user` VALUES ('2', 'admin_liam', '', 'liam.admin@platform.com', '07700900002', 'USERNAME_PASSWORD', null, 'ADMIN', 'ACTIVE', '2025-06-27 02:08:16', null, '55.872100', '-4.288200');
INSERT INTO `user` VALUES ('3', 'volunteer_olivia', null, 'olivia.v@example.com', '07700900103', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.865200', '-4.257600');
INSERT INTO `user` VALUES ('4', 'volunteer_noah', null, 'noah.v@example.com', '07700900104', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.858700', '-4.244000');
INSERT INTO `user` VALUES ('5', 'volunteer_emma', null, 'emma.v@example.com', '07700900105', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.879400', '-4.300300');
INSERT INTO `user` VALUES ('6', 'volunteer_james', null, 'james.v@example.com', '07700900106', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.845200', '-4.252800');
INSERT INTO `user` VALUES ('7', 'volunteer_ava', null, 'ava.v@example.com', '07700900107', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.862500', '-4.280000');
INSERT INTO `user` VALUES ('8', 'volunteer_william', null, 'william.v@example.com', '07700900108', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.901100', '-4.261200');
INSERT INTO `user` VALUES ('9', 'volunteer_sophia', null, 'sophia.v@example.com', '07700900109', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, null, null);
INSERT INTO `user` VALUES ('10', 'volunteer_benjamin', null, 'benjamin.v@example.com', '07700900110', 'EMAIL', null, 'VOLUNTEER', 'INACTIVE', '2025-06-27 02:08:16', null, '55.882200', '-4.295400');
INSERT INTO `user` VALUES ('11', 'volunteer_isabella', null, 'isabella.v@example.com', '07700900111', 'EMAIL', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.860900', '-4.241300');
INSERT INTO `user` VALUES ('12', 'volunteer_lucas', null, 'lucas.v@example.com', '07700900112', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.856000', '-4.265000');
INSERT INTO `user` VALUES ('13', 'user_mia', null, 'mia@example.com', '07700900213', 'EMAIL', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.864200', '-4.251800');
INSERT INTO `user` VALUES ('14', 'user_ethan', null, 'ethan@example.com', '07700900214', 'EMAIL', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.859100', '-4.255100');
INSERT INTO `user` VALUES ('15', 'user_harper', null, 'harper@example.com', '07700900215', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.875500', '-4.291100');
INSERT INTO `user` VALUES ('16', 'user_logan', null, 'logan@example.com', '07700900216', 'EMAIL', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.853300', '-4.240500');
INSERT INTO `user` VALUES ('17', 'user_evelyn', null, 'evelyn@example.com', '07700900217', 'EMAIL', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, null, null);
INSERT INTO `user` VALUES ('18', 'user_aiden', null, 'aiden@example.com', '07700900218', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-06-27 02:08:16', null, '55.866700', '-4.277800');
INSERT INTO `user` VALUES ('21', 'userv3fb13', null, null, '07884009172', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-06-28 00:59:48', null, '55.873955', '-4.293380');
INSERT INTO `user` VALUES ('125', 'userz9qpbp', null, null, '07886778998', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-07-29 18:33:15', null, null, null);
INSERT INTO `user` VALUES ('126', 'usereb1iod', null, null, '07883889887', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-02 20:45:22', null, '55.875994', '-4.302438');
INSERT INTO `user` VALUES ('127', 'usericgg5f', null, null, '07885887874', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-08-06 19:44:15', null, null, null);
INSERT INTO `user` VALUES ('128', 'user3jjkrx', null, null, '07886775432', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-08-12 15:05:01', null, '55.873955', '-4.293380');
INSERT INTO `user` VALUES ('129', 'userjq0tp5', null, null, '07886778987', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-08-17 02:31:09', null, null, null);
INSERT INTO `user` VALUES ('130', 'user2thrp9', null, null, '07899876678', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-20 00:16:22', null, '55.872717', '-4.299162');
INSERT INTO `user` VALUES ('131', 'user5nb0nr', null, null, '07886789876', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-21 22:37:00', null, null, null);
INSERT INTO `user` VALUES ('132', 'user37sc4k', null, null, '07883998765', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-21 22:38:53', null, null, null);
INSERT INTO `user` VALUES ('133', 'userrh79l9', null, null, '07882997876', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-21 22:40:09', null, '55.872717', '-4.299162');
INSERT INTO `user` VALUES ('134', 'userl34f50', null, null, '07886778765', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-22 01:19:29', null, '51.507218', '-0.127586');
INSERT INTO `user` VALUES ('135', 'user7qw3dy', null, null, '07884009173', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-22 23:12:08', null, '55.873313', '-4.289055');
INSERT INTO `user` VALUES ('136', 'useratj1aw', null, null, '07887009172', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-08-23 21:48:42', null, '55.873255', '-4.288997');
INSERT INTO `user` VALUES ('137', 'userrzmhyw', null, null, '07884990873', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-08-24 00:54:49', null, '55.873243', '-4.288969');
INSERT INTO `user` VALUES ('381', 'userksxvk0', null, null, '07700000001', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('382', 'useru4x4zw', null, null, '07700000002', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('383', 'userjszxd1', null, null, '07700000003', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('384', 'userwayndp', null, null, '07700000004', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('385', 'user5k6vo3', null, null, '07700000005', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('386', 'userf923ae', null, null, '07700000006', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('387', 'useriersrd', null, null, '07700000007', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('388', 'useradz0f0', null, null, '07700000008', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('389', 'usernfkzsp', null, null, '07700000009', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('390', 'usermx7ibz', null, null, '07700000010', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('391', 'userw2cd6v', null, null, '07700000011', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('392', 'user9kde3v', null, null, '07700000012', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('393', 'userkrab1a', null, null, '07700000013', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('394', 'usermbr9lv', null, null, '07700000014', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('395', 'user131zq2', null, null, '07700000015', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:39', null, null, null);
INSERT INTO `user` VALUES ('396', 'userphvpct', null, null, '07700000016', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('397', 'userffrl9m', null, null, '07700000017', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('398', 'userc6ldlk', null, null, '07700000018', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('399', 'usero3t5hn', null, null, '07700000019', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('400', 'useruy0n2g', null, null, '07700000020', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('401', 'user9cu0wp', null, null, '07700000021', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('402', 'userrm6h3o', null, null, '07700000022', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('403', 'userjm5yiv', null, null, '07700000023', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('404', 'userbndi4q', null, null, '07700000024', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('405', 'userqycsla', null, null, '07700000025', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('406', 'userwjhl1b', null, null, '07700000026', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('407', 'userygwo40', null, null, '07700000027', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('408', 'userr0349c', null, null, '07700000028', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('409', 'userznmo3q', null, null, '07700000029', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('410', 'userot027p', null, null, '07700000030', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('411', 'user4ev1eb', null, null, '07700000031', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('412', 'user147f53', null, null, '07700000032', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('413', 'user1d7sdu', null, null, '07700000033', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('414', 'useryfd93m', null, null, '07700000034', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('415', 'userstf3u8', null, null, '07700000035', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('416', 'usera5m8le', null, null, '07700000036', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('417', 'userbmjbhr', null, null, '07700000037', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('418', 'user6n7tni', null, null, '07700000038', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('419', 'userp27k4a', null, null, '07700000039', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('420', 'userrrw19a', null, null, '07700000040', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('421', 'user7v2393', null, null, '07700000041', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('422', 'userukavzp', null, null, '07700000042', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('423', 'useru2ta87', null, null, '07700000043', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('424', 'usermenpnj', null, null, '07700000044', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('425', 'userdspbgf', null, null, '07700000045', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('426', 'user7o9srk', null, null, '07700000046', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('427', 'userggd96o', null, null, '07700000047', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:40', null, null, null);
INSERT INTO `user` VALUES ('428', 'usera2la08', null, null, '07700000048', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:41', null, null, null);
INSERT INTO `user` VALUES ('429', 'usergksnbc', null, null, '07700000049', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:41', null, null, null);
INSERT INTO `user` VALUES ('430', 'userojj0ty', null, null, '07700000050', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-25 00:09:41', null, null, null);
INSERT INTO `user` VALUES ('431', 'uservxrizj', null, null, '07877656787', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-26 00:09:46', null, '55.873236', '-4.288926');
INSERT INTO `user` VALUES ('432', 'userbq2bll', null, null, '07884991872', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-08-27 16:12:55', null, '55.874025', '-4.291583');
INSERT INTO `user` VALUES ('433', 'user9fvecg', null, null, '07886778909', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-09-03 17:48:58', null, '55.873955', '-4.293380');
INSERT INTO `user` VALUES ('434', 'userfdk05o', null, null, '07886776543', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-09-03 18:57:19', null, '55.873955', '-4.293380');
INSERT INTO `user` VALUES ('435', 'user1i0edv', null, null, '07886754321', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-09-03 19:26:22', null, '55.873955', '-4.293380');
INSERT INTO `user` VALUES ('436', 'userwzlhjh', null, null, '07678909876', 'PHONE', null, 'REGULAR_USER', 'ACTIVE', '2025-09-03 19:27:10', null, null, null);
INSERT INTO `user` VALUES ('437', 'userhxbh0j', null, null, '07378667364', 'PHONE', null, 'VOLUNTEER', 'ACTIVE', '2025-09-12 02:56:29', null, '55.873607', '-4.292580');

-- ----------------------------
-- Table structure for volunteer_log
-- ----------------------------
DROP TABLE IF EXISTS `volunteer_log`;
CREATE TABLE `volunteer_log` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'Unique identifier for the log entry',
  `user_id` int(11) NOT NULL COMMENT 'ID of the volunteer who earned the credit',
  `log_date` date NOT NULL COMMENT 'The date the credit was earned',
  `awarded_hours` double(5,1) NOT NULL COMMENT 'The number of volunteer hours awarded for the activity',
  `activity_description` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'A short, human-readable description of the activity performed',
  `source_type` enum('GROUP_ACTIVITY','SOLO_RESCUE','MANUAL_ADJUSTMENT') COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'The type of activity that generated this log',
  `source_id` int(11) DEFAULT NULL COMMENT 'The ID of the group_activity or solo_rescue (can be NULL for manual adjustments)',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Timestamp when this log entry was created',
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `volunteer_log_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='A ledger of all awarded volunteer hours and credits for each user';

-- ----------------------------
-- Records of volunteer_log
-- ----------------------------
INSERT INTO `volunteer_log` VALUES ('8', '432', '2025-08-27', '3.0', 'Easter Adoption Event', 'GROUP_ACTIVITY', '8', '2025-08-27 16:19:37');
INSERT INTO `volunteer_log` VALUES ('9', '21', '2025-09-03', '3.0', 'Easter Adoption Event', 'GROUP_ACTIVITY', '8', '2025-09-03 18:53:39');
INSERT INTO `volunteer_log` VALUES ('10', '437', '2025-09-12', '3.0', 'Easter Adoption Event', 'GROUP_ACTIVITY', '8', '2025-09-12 03:03:26');
