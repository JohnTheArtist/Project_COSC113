from fixtures import prepare_fixture
"""Shared activity/meeting reservation tests, isolated from live data."""
from pathlib import Path
from datetime import date, timedelta
import tempfile
import shutil
import subprocess

ROOT=Path(__file__).resolve().parents[1]
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
passed=0

def run(p,commands,user='admin',password='Admin113!'):
    result=subprocess.run([str(JDK/'java'),'-cp',str(classes),'Main'],cwd=p,
        input=user+'\n'+password+'\n'+commands,text=True,capture_output=True,timeout=8)
    assert result.returncode==0 and not result.stderr,result.stderr
    return result.stdout

def has(output,*texts):
    for text in texts: assert text in output,'Missing '+text+'\n'+output

def snapshot(p): return {f.name:f.read_bytes() for f in p.glob('*.txt')}

def unchanged(p,commands,*texts,user='admin',password='Admin113!'):
    before=snapshot(p);out=run(p,commands,user,password)
    has(out,*texts)
    assert snapshot(p)==before,'Unexpected data modification'
    return out

def check(name,action):
    global passed
    with tempfile.TemporaryDirectory(prefix='bowie-shared-') as tmp:
        p=Path(tmp)
        for f in ROOT.glob('*.txt'):
            if f.name!='REVISION_ET_DEMO.txt': shutil.copyfile(f,p/f.name)
        prepare_fixture(p)
        try: action(p)
        except Exception as e: raise AssertionError(name+': '+str(e)) from e
    passed+=1
    print('PASS',name)

def activity(day='2026-11-30',start='14:30',end='15:30',room='R001',capacity=10):
    return f'4\n3\nAX\nC001\nNew activity\n{day}\n{room}\n{start}\n{end}\n{capacity}\n0\n0\n'

def meeting(day='2026-12-05',start='14:30',end='15:30',room='R001'):
    return f'11\n4\nMX\nC001\n{room}\n{day}\n{start}\n{end}\n10\nAgenda\n0\n0\n'

def update(day='2026-12-05',start='14:00',end='16:00',room='R001',capacity=20):
    return f'4\n4\nA001\nUpdated title\n{day}\n{room}\n{start}\n{end}\n{capacity}\n0\n0\n'

def roundtrip(p):
    has(run(p,update(day='2028-04-01',room='M001',start='09:00',end='10:30',capacity=18)), 'Activity updated and saved.')
    assert 'A001|C001|Updated title|2028-04-01|M001|18|09:00|10:30' in (p/'activities.txt').read_text()
    has(run(p,'5\n3\nA001\n0\n0\n'),'Library Room 202','09:00-10:30','Registered participants: 2','Available places: 16')

def same_session_refs(p):
    commands=update(day='2028-04-01',room='R002',capacity=22).removesuffix('0\n')+'5\n3\nA001\n0\n0\n'
    has(run(p,commands),'Activity updated and saved.','Computer Lab 2','Registered participants: 2','Available places: 20')

def rollback(p):
    (p/'activities.txt').chmod(0o444)
    before=snapshot(p)
    commands=update(day='2028-04-01',room='R002',capacity=22).removesuffix('0\n')+'5\n3\nA001\n0\n0\n'
    out=run(p,commands)
    has(out,'Activity changes were cancelled.','Java Study Session','2026-12-05 14:00-16:00','R001 - Library Room 101','Available places: 18')
    assert ' - Updated title |' not in out
    assert snapshot(p)==before
    unchanged(p,activity(day='2028-05-01'),'The activity was not added.')

def release_old_slot(p):
    has(run(p,update(day='2028-04-01')),'Activity updated and saved.')
    has(run(p,meeting()),'Meeting scheduled and saved.')
    unchanged(p,meeting(day='2028-04-01').replace('MX\n','MY\n'),'already reserved')

def failed_move_keeps_old_slot(p):
    (p/'activities.txt').chmod(0o444)
    unchanged(p,update(day='2028-04-01'),'Activity changes were cancelled.')
    unchanged(p,meeting(),'already reserved')
    has(run(p,meeting(day='2028-04-01')),'Meeting scheduled and saved.')

def rename(p):
    has(run(p,'10\n3\nR001\nShared renamed room\n30\n0\n4\n2\nA001\n0\n11\n2\nM001\n0\n0\n'),'Location updated and saved.','R001 - Shared renamed room','Computer Science Club | Shared renamed room')
    has(run(p,'4\n2\nA001\n0\n11\n2\nM001\n0\n0\n'),'Shared renamed room')

def corrupt(p,name,data):
    (p/name).write_text(data)
    unchanged(p,'0\n','Startup stopped.')

def activity_full(p,overflow=False):
    total=101 if overflow else 100
    (p/'activities.txt').write_text(''.join(f'A{i:03}|C001|Activity {i}|{date(2028,1,1)+timedelta(days=i)}|R001|20|08:00|09:00\n' for i in range(1,total+1)))
    unchanged(p,'4\n3\n0\n0\n','Startup stopped.' if overflow else 'The activity array is full.')

with tempfile.TemporaryDirectory(prefix='bowie-shared-classes-') as tmp:
    classes=Path(tmp)
    build=subprocess.run([str(JDK/'javac'),'-Xlint:all','-d',str(classes)]+[str(f) for f in (ROOT/'src').glob('*.java')],capture_output=True,text=True)
    assert build.returncode==0 and not build.stderr,build.stderr
    check('activity blocked by meeting',lambda p: unchanged(p,activity(),'already reserved'))
    check('meeting blocked by activity',lambda p: unchanged(p,meeting(),'already reserved'))
    check('activity blocked by another activity',lambda p: unchanged(p,activity(day='2026-12-05'),'already reserved'))
    check('activity update blocked by meeting',lambda p: unchanged(p,update(day='2026-11-30'),'already reserved'))
    check('activity update blocked by another activity',lambda p: unchanged(p,update(day='2026-12-08',room='R002',start='16:00',end='17:00'),'already reserved'))
    check('meeting update blocked by activity',lambda p: unchanged(p,'11\n5\nM001\nR001\n2026-12-05\n15:00\n16:00\n0\n0\n','already reserved'))
    check('activity immediately after meeting allowed',lambda p: has(run(p,activity(start='16:00',end='17:00')),'Activity added and saved.'))
    check('activity immediately before meeting allowed',lambda p: has(run(p,activity(start='13:00',end='14:00')),'Activity added and saved.'))
    check('meeting immediately after activity allowed',lambda p: has(run(p,meeting(start='16:00',end='17:00')),'Meeting scheduled and saved.'))
    check('meeting immediately before activity allowed',lambda p: has(run(p,meeting(start='13:00',end='14:00')),'Meeting scheduled and saved.'))
    check('activity immediately after activity allowed',lambda p: has(run(p,activity(day='2026-12-05',start='16:00',end='17:00')),'Activity added and saved.'))
    check('same time different location allowed',lambda p: has(run(p,activity(room='R002')),'Activity added and saved.'))
    check('same location different date allowed',lambda p: has(run(p,activity(day='2028-05-01')),'Activity added and saved.'))
    check('activity update ignores itself',lambda p: has(run(p,update()),'Activity updated and saved.'))
    check('activity references persist across restart',roundtrip)
    check('existing registration references see changes immediately',same_session_refs)
    check('activity writes restore all fields',rollback)
    check('successful move releases old slot',release_old_slot)
    check('failed move preserves old slot',failed_move_keeps_old_slot)
    check('location name shared by activities and meetings',rename)
    check('location shrinking constrained by activity',lambda p: unchanged(p,'10\n3\nR001\nLibrary\n19\n0\n0\n','cover all existing meeting and activity reservations'))
    check('location shrinking to exact reservation capacity allowed',lambda p: has(run(p,'10\n3\nR001\nLibrary\n20\n0\n0\n'),'Location updated and saved.'))
    check('activity above location capacity refused',lambda p: unchanged(p,activity(day='2028-05-01',capacity=31),'Invalid capacity:'))
    check('activity capacity below registration count refused',lambda p: unchanged(p,update(capacity=1),'Invalid capacity:'))
    check('activity capacity equals registration count allowed',lambda p: has(run(p,update(capacity=2)),'Activity updated and saved.'))
    check('moving activity to smaller location refused',lambda p: unchanged(p,update(room='M001',capacity=21),'Invalid capacity:'))
    check('unknown location refused',lambda p: unchanged(p,activity(room='R999'),'Location not found.'))
    check('location names cannot replace IDs',lambda p: unchanged(p,activity(room='Library Room 101'),'Location not found.'))
    for start,end in [('24:00','25:00'),('9:00','10:00'),('15:00','14:00'),('14:00','14:00'),('23:00','01:00')]:
        check('invalid activity times '+start+' '+end,lambda p,s=start,e=end: unchanged(p,activity(start=s,end=e),'Invalid times:'))
    check('officer conflict includes another club meeting',lambda p: unchanged(p,activity(start='15:15',end='15:45'),'already reserved',user='officer',password='Officer113!'))
    check('officer cannot modify another club activity',lambda p: unchanged(p,'4\n4\nA002\n0\n0\n','Access denied.',user='officer',password='Officer113!'))
    check('mentor cannot edit scheduled activity',lambda p: unchanged(p,'4\n4\n0\n0\n','Access denied.',user='mentor',password='Mentor113!'))
    check('EOF during schedule entry',lambda p: unchanged(p,'4\n3\nAX\nC001\nTitle\n2028-01-01\nR001\n08:00\n','Goodbye!'))
    check('old six-field format fails without rewriting',lambda p: corrupt(p,'activities.txt','A001|C001|Title|2026-12-05|Library Room 101|20\n'))
    for data in [
        'A001|C001|Title|2026-12-05|R999|20|14:00|16:00\n',
        'A001|C001|Title|2026-12-05|R001|31|14:00|16:00\n',
        'A001|C001|Title|2026-12-05|R001|20|25:00|26:00\n',
        'A001|C001|Title|2026-12-05|R001|20|14:00|14:00\n',
        'A001|C001|Title|2026-12-05|R001|20|14:00|16:00\nA002|C002|Title|2026-12-05|r001|10|15:00|17:00\n',
        'A001|C001|Title|2026-11-30|R001|20|14:00|15:00\n']:
        check('invalid activity file '+str(passed),lambda p,d=data: corrupt(p,'activities.txt',d))
    check('loaded meeting conflicts with loaded activity',lambda p: corrupt(p,'meetings.txt','M001|C001|R001|2026-12-05|14:30|15:30|10|Agenda|||\n'))
    check('activity array full',activity_full)
    check('activity file overflow',lambda p: activity_full(p,True))
print(f'\n{passed} shared schedule checks passed. Live data unchanged.')
