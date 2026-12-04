ALTER TABLE task DROP CONSTRAINT fk_task_group_category;

ALTER TABLE task
    ADD CONSTRAINT fk_task_group_category
    FOREIGN KEY (group_id, category)
    REFERENCES group_category (group_id, name)
    ON UPDATE CASCADE
    ON DELETE RESTRICT;
