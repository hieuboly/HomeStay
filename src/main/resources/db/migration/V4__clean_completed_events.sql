-- Từ nay event xử lý xong sẽ tự xóa (completion-mode=delete); dọn nốt các event cũ vì có chứa email khách.
DELETE FROM EVENT_PUBLICATION WHERE COMPLETION_DATE IS NOT NULL;
