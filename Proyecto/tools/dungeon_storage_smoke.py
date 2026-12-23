"""Exercise the migration SQL against the exported Room v4 tables, without Android."""
import sqlite3, re, json, tempfile
from pathlib import Path
root = Path(__file__).resolve().parents[1]
db_source = next((root/'shared/src/androidMain').rglob('AjedrezDatabase.kt')).read_text()
schema = json.loads(next((root/'shared/schemas').rglob('4.json')).read_text())['database']
sql = re.search(r'CREATE TABLE IF NOT EXISTS captive_cases .*?\)',db_source,re.S)[0]
with tempfile.TemporaryDirectory() as temp:
    fn = Path(temp)/'game.db'
    db = sqlite3.connect(fn)
    for entity in schema['entities']:
        db.execute(entity['createSql'].replace('${TABLE_NAME}',entity['tableName']))
    db.execute("INSERT INTO army_progression VALUES(0,'saved')")
    db.execute(sql)
    db.execute(sql)
    query = 'INSERT OR IGNORE INTO captive_cases VALUES (?,?,?,?,?,?,?,?,?)'
    row = ('a:cap1_isolde','I','a_ch1','cap1_isolde','Mara',11,'LUNA NUEVA','Fase lunar','')
    db.execute(query,row)
    db.execute("UPDATE captive_cases SET letters='AÑBC' WHERE id=?", (row[0],))
    db.execute(query,row)
    db.commit()
    db.close()
    db = sqlite3.connect(fn)
    assert db.execute('SELECT letters FROM captive_cases ORDER BY rowid DESC').fetchall()==[('AÑBC',)]
    assert db.execute('SELECT serialized FROM army_progression').fetchone()==('saved',)
    db.execute(query,('b:cap1_isolde',)+row[1:])
    assert db.execute('SELECT count(*) FROM captive_cases').fetchone()==(2,)
    db.execute('DELETE FROM captive_cases')
    assert db.execute('SELECT count(*) FROM captive_cases').fetchone()==(0,)
    db.close()
print('OK: SQLite 4 -> 5, existing data, duplicate, reopen, separate expeditions, reset')
