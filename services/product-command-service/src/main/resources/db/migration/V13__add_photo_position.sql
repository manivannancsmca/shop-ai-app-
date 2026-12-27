-- An admin can change the order of the photos. The old photos all get 0, and then the id decides as before.
ALTER TABLE extra_photos
    ADD COLUMN position INT NOT NULL DEFAULT 0;
