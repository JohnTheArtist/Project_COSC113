from fixtures import prepare_fixture
"""Mentor feedback regression checks using temporary copies of the data."""
from pathlib import Path
from datetime import date
import tempfile
import shutil
import subprocess
ROOT=Path(__file__).resolve().parents[1]
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
passed=0

def run(p,commands,user='mentor',password='Mentor113!'):
    r=subprocess.run([str(JDK/'java'),'-cp',str(classes),'Main'],cwd=p,
                     input=user+'\n'+password+'\n'+commands,text=True,capture_output=True,timeout=8)
    assert r.returncode==0 and not r.stderr,r.stderr
    return r.stdout

def has(output,*texts):
    for text in texts: assert text in output,'Missing '+text+'\n'+output

def snapshot(p): return {f.name:(f.read_bytes() if f.is_file() else 'DIRECTORY') for f in p.glob('*.txt')}

def readonly(p,commands,*texts,user='mentor',password='Mentor113!'):
    before=snapshot(p);out=run(p,commands,user,password)
    has(out,*texts);assert snapshot(p)==before,'Unexpected modification'
    return out

def check(name,action):
    global passed
    with tempfile.TemporaryDirectory(prefix='bowie-feedback-') as tmp:
        p=Path(tmp)
        for f in ROOT.glob('*.txt'):
            if f.name!='REVISION_ET_DEMO.txt': shutil.copyfile(f,p/f.name)
        prepare_fixture(p)
        try: action(p)
        except Exception as e: raise AssertionError(name+': '+str(e)) from e
    passed+=1;print('PASS',name)

def roundtrip(p):
    has(run(p,'12\n4\nFB003\nC001\nReview the array exercises.\n5\nfb003\nReview arrays and TXT files.\n0\n0\n'),
        'Recommendation added and saved.','Recommendation updated and saved.')
    records=(p/'mentor_feedback.txt').read_text().splitlines()
    assert len(records)==3 and records[-1]==f'FB003|C001|F001|{date.today()}|Review arrays and TXT files.'
    has(run(p,'12\n3\nFB003\n0\n0\n'), 'F001 - Morgan Reed','Review arrays and TXT files.')

def second_mentor(p):
    with (p/'users.txt').open('a') as f:f.write('mentor2|Other113!|MENTOR|F002\n')
    with (p/'club_assignments.txt').open('a') as f:f.write('mentor2|C001\n')
    readonly(p,'12\n5\nFB001\n0\n0\n','Access denied.',user='mentor2',password='Other113!')
    has(run(p,'12\n4\nFB003\nC001\nSecond mentor advice.\n0\n0\n','mentor2','Other113!'),'Recommendation added and saved.')
    assert 'FB003|C001|F002|' in (p/'mentor_feedback.txt').read_text()
    readonly(p,'12\n5\nFB003\n0\n0\n','Access denied.')

def reassignment(p):
    has(run(p,'7\n5\nmentor\nC001\n0\n0\n','admin','Admin113!'),'Assignment removed and saved.')
    out=readonly(p,'12\n1\n3\nFB001\n5\nFB001\n4\nFB003\nC001\n0\n0\n','Access denied.','Feedback records: 1')
    assert 'Recommendation: Include array' not in out
    readonly(p,'12\n3\nFB001\n0\n0\n','Recommendation: Include array',user='admin',password='Admin113!')
    assert 'FB001|C001|F001|' in (p/'mentor_feedback.txt').read_text()

def rollback(p):
    (p/'mentor_feedback.txt').chmod(0o444)
    out=readonly(p,'12\n4\nFB003\nC001\nNew text\n5\nFB001\nEdited text\n1\n0\n0\n',
        'Recommendation was not added.','Recommendation was not changed.','Feedback records: 2','Recommendation: Include array')
    assert 'Recommendation: Edited text' not in out and 'Recommendation: New text' not in out

def rename(p):
    out=run(p,'6\n4\nF001\nRenamed Mentor\n0\n1\n4\nC001\nRenamed Club\n0\n12\n3\nFB001\n0\n0\n','admin','Admin113!')
    has(out,'Renamed Mentor','Renamed Club')
    has(run(p,'12\n3\nFB001\n0\n0\n'),'F001 - Renamed Mentor','C001 - Renamed Club')

def full(p,overflow=False):
    total=1001 if overflow else 1000
    (p/'mentor_feedback.txt').write_text(''.join(f'FB{i}|C001|F001|2026-12-01|Advice {i}\n' for i in range(total)))
    readonly(p,'12\n4\n0\n0\n','Startup stopped.' if overflow else 'The feedback array is full.')
    if not overflow:
        has(run(p,'12\n5\nFB0\nEdited full-array record.\n0\n0\n'),'Recommendation updated and saved.')

def corrupt(p,data):
    (p/'mentor_feedback.txt').write_text(data)
    readonly(p,'0\n','Startup stopped.')

def missing(p):
    (p/'mentor_feedback.txt').unlink();readonly(p,'0\n','Startup stopped.')

def directory(p):
    (p/'mentor_feedback.txt').unlink();(p/'mentor_feedback.txt').mkdir();readonly(p,'0\n','Startup stopped.')

def officer_filter(p):
    out=readonly(p,'12\n1\n2\nC002\n3\nFB002\n0\n0\n','Feedback records: 1','Access denied.',user='officer',password='Officer113!')
    assert 'Recommendation: Prepare a short' not in out

with tempfile.TemporaryDirectory(prefix='bowie-feedback-classes-') as tmp:
    classes=Path(tmp)
    build=subprocess.run([str(JDK/'javac'),'-Xlint:all','-d',str(classes)]+[str(f) for f in (ROOT/'src').glob('*.java')],capture_output=True,text=True)
    assert build.returncode==0 and not build.stderr,build.stderr
    check('mentor sees both assigned clubs',lambda p:readonly(p,'12\n1\n0\n0\n','Feedback records: 2','FB001','FB002'))
    check('admin can read but cannot author or edit',lambda p:readonly(p,'12\n1\n4\n5\n0\n0\n','Feedback records: 2','Access denied.',user='admin',password='Admin113!'))
    check('officer cannot author or edit',lambda p:readonly(p,'12\n4\n5\n0\n0\n','Access denied.',user='officer',password='Officer113!'))
    check('member denied menu',lambda p:readonly(p,'12\n0\n','Access denied.',user='member',password='Member113!'))
    check('officer sees only assigned club comments',officer_filter)
    check('mentor cannot write to unassigned club',lambda p:readonly(p,'12\n4\nFB003\nC003\n0\n0\n','Access denied.'))
    check('add edit and restart preserve author and date',roundtrip)
    check('cannot edit another mentors comment',second_mentor)
    check('history retained after reassignment with access revoked',reassignment)
    check('write failures restore memory and preserve file',rollback)
    check('faculty and club name changes remain linked',rename)
    check('case-insensitive duplicate ID',lambda p:readonly(p,'12\n4\nfb001\n0\n0\n','Invalid or duplicate feedback ID.'))
    check('empty ID',lambda p:readonly(p,'12\n4\n\n0\n0\n','Invalid or duplicate feedback ID.'))
    check('delimiter in ID',lambda p:readonly(p,'12\n4\nFB|3\n0\n0\n','Invalid or duplicate feedback ID.'))
    check('blank recommendation',lambda p:readonly(p,'12\n4\nFB003\nC001\n   \n0\n0\n','Recommendation cannot be empty'))
    check('delimiter in recommendation',lambda p:readonly(p,'12\n4\nFB003\nC001\nA|B\n0\n0\n','Recommendation cannot be empty'))
    check('invalid edited recommendation',lambda p:readonly(p,'12\n5\nFB001\n|\n0\n0\n','Recommendation cannot be empty'))
    check('missing feedback search',lambda p:readonly(p,'12\n3\nUNKNOWN\n0\n0\n','Feedback not found.'))
    check('missing feedback edit',lambda p:readonly(p,'12\n5\nUNKNOWN\n0\n0\n','Feedback not found.'))
    check('club filter',lambda p:readonly(p,'12\n2\nc001\n0\n0\n','Feedback records: 1'))
    check('EOF during add',lambda p:readonly(p,'12\n4\nFB003\nC001\n','Goodbye!'))
    check('EOF during edit',lambda p:readonly(p,'12\n5\nFB001\n','Goodbye!'))
    check('array full still permits edit',full)
    check('array overflow on load',lambda p:full(p,True))
    check('missing data file',missing)
    check('file path is directory',directory)
    for data in ['','FB001|C001|F001|2026-12-01|Text\nfb001|C002|F001|2026-12-01|Text\n',
        'FB001|C999|F001|2026-12-01|Text\n','FB001|C001|F999|2026-12-01|Text\n',
        'FB001|C001|F001|2027-02-29|Text\n','FB001|C001|F001|2026-12-01|\n',
        'FB001|C001|F001|2026-12-01|Text|extra\n']:
        if data=='':
            def empty(p):
                (p/'mentor_feedback.txt').write_text('');readonly(p,'12\n1\n0\n0\n','Feedback records: 0')
            check('empty valid feedback file',empty)
        else:check('invalid file '+str(passed),lambda p,d=data:corrupt(p,d))
print(f'\n{passed} feedback checks passed. Live data unchanged.')
