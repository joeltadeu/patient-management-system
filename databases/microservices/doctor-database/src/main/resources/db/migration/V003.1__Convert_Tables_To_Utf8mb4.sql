-- latin1 cannot store every name
ALTER TABLE `speciality` CONVERT TO CHARACTER SET utf8mb4;
ALTER TABLE `doctor` CONVERT TO CHARACTER SET utf8mb4;
