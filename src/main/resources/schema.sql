CREATE TABLE IF NOT EXISTS Projects (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT    NOT NULL UNIQUE,
    width       INTEGER NOT NULL CHECK (width  BETWEEN 1 AND 8000),
    height      INTEGER NOT NULL CHECK (height BETWEEN 1 AND 8000),
    background  TEXT    NOT NULL,
    created_at  TEXT    NOT NULL,
    updated_at  TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS Layers (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id    INTEGER NOT NULL REFERENCES Projects(id) ON DELETE CASCADE,
    name          TEXT    NOT NULL,
    type          TEXT    NOT NULL CHECK (type IN ('RASTER', 'TEXT')),
    position      INTEGER NOT NULL,
    opacity       INTEGER NOT NULL DEFAULT 100 CHECK (opacity BETWEEN 0 AND 100),
    visible       INTEGER NOT NULL DEFAULT 1,
    locked        INTEGER NOT NULL DEFAULT 0,
    effects       TEXT    NOT NULL DEFAULT '',
    text_content  TEXT,
    font          TEXT
);
CREATE INDEX IF NOT EXISTS idx_layers_project ON Layers(project_id, position);

CREATE TABLE IF NOT EXISTS LayerImages (
    layer_id  INTEGER PRIMARY KEY REFERENCES Layers(id) ON DELETE CASCADE,
    width     INTEGER NOT NULL,
    height    INTEGER NOT NULL,
    pixels    BLOB    NOT NULL
);

CREATE TABLE IF NOT EXISTS History (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id  INTEGER NOT NULL REFERENCES Projects(id) ON DELETE CASCADE,
    seq         INTEGER NOT NULL,
    action      TEXT    NOT NULL,
    payload     TEXT,
    created_at  TEXT    NOT NULL,
    UNIQUE (project_id, seq)
);

CREATE TABLE IF NOT EXISTS Palettes (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    name    TEXT NOT NULL UNIQUE,
    colors  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS Settings (
    key    TEXT PRIMARY KEY,
    value  TEXT NOT NULL
);
