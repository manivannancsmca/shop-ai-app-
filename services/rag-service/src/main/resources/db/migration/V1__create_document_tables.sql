-- A help document. Its texts are in document_versions
CREATE TABLE documents (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    title             VARCHAR(150) NOT NULL,
    latest_version    INT          NOT NULL,
    published_version INT          NULL,      -- customers see this version. NULL = they see nothing
    indexed_version   INT          NULL,      -- the search has this version. IndexJob makes it equal
    lock_version      BIGINT       NOT NULL
);

-- Every save adds a row. We never change a row, so we always know what customers could read
CREATE TABLE document_versions (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT       NOT NULL,
    version     INT          NOT NULL,
    title       VARCHAR(150) NOT NULL,
    text        MEDIUMTEXT   NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    UNIQUE (document_id, version),
    FOREIGN KEY (document_id) REFERENCES documents (id)
);
