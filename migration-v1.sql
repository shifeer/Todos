CREATE TABLE todos (uid TEXT NOT NULL PRIMARY KEY, text TEXT NOT NULL, importance TEXT NOT NULL, color INTEGER NOT NULL, deadline INTEGER, isDone INTEGER NOT NULL);
PRAGMA user_version = 1;
INSERT INTO todos VALUES ('demo','Проверка миграции','HIGH',-1,NULL,0);
