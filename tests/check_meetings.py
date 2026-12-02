from fixtures import prepare_fixture
"""Meeting and location integration checks on temporary copies only."""
from pathlib import Path
import subprocess
import tempfile
import shutil
from datetime import date, timedelta
ROOT=Path(__file__).resolve().parents[1]
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
passed=0

def run(p,commands,user='admin',password='Admin113!'):
    result=subprocess.run([str(JDK/'java'),'-cp',str(classes),'Main'],cwd=p,
                          input=user+'\n'+password+'\n'+commands,text=True,capture_output=True,timeout=8)
    assert result.returncode==0 and not result.stderr,result.stderr
    return result.stdout

def has(output,*texts):
    for text in texts: assert text in output, 'Missing '+text+'\n'+output

def snapshot(p): return {f.name:f.read_bytes() for f in p.glob('*.txt')}

def readonly(p,commands,*texts,user='admin',password='Admin113!'):
    before=snapshot(p)
    output=run(p,commands,user,password)
    has(output,*texts)
    assert snapshot(p)==before,'Unexpected write'
    return output

def check(name,action):
    global passed
    with tempfile.TemporaryDirectory(prefix='bowie-meetings-') as tmp:
        p=Path(tmp)
        for f in ROOT.glob('*.txt'):
            if f.name!='REVISION_ET_DEMO.txt': shutil.copyfile(f,p/f.name)
        prepare_fixture(p)
        try: action(p)
        except Exception as e: raise AssertionError(name+': '+str(e)) from e
    passed+=1
    print('PASS',name)

def add(start,end,room='R001',day='2026-11-30',capacity='10',agenda='Test agenda'):
    return f'11\n4\nM004\nC001\n{room}\n{day}\n{start}\n{end}\n{capacity}\n{agenda}\n0\n0\n'

def roundtrip(p):
    has(run(p,'10\n2\nR005\nNew Room\n12\n3\nR005\nUpdated Room\n15\n0\n11\n4\nM004\nC001\nR005\n2028-02-29\n10:00\n11:00\n10\nOriginal agenda\n5\nM004\nR005\n2028-03-01\n11:00\n12:00\n12\nUpdated agenda\n6\nM004\nS001\nPRESENT\n7\nM004\nDiscussion completed\nDecision recorded\nAction assigned\n0\n0\n'),
        'Location added and saved.','Location updated and saved.','Meeting scheduled and saved.',
        'Meeting updated and saved.','Meeting attendance saved.','Meeting report saved.')
    has(run(p,'11\n2\nM004\n0\n0\n'),'Updated Room','2028-03-01 11:00-12:00','Updated agenda',
        'Discussion summary: Discussion completed','Decisions: Decision recorded','Action items: Action assigned','Recorded present: 1')

def boundary(p,start,end):
    has(run(p,add(start,end)),'Meeting scheduled and saved.')
    has(run(p,'11\n2\nM004\n0\n0\n'),start+'-'+end)

def rollback(p):
    (p/'meetings.txt').chmod(0o444)
    readonly(p,add('16:00','17:00'),'Meeting was not added.')
    output=readonly(p,'11\n5\nM001\nR002\n2028-01-01\n10:00\n11:00\n20\nChanged agenda\n7\nM001\nChanged summary\nChanged decisions\nChanged actions\n2\nM001\n0\n0\n',
        'Meeting was not changed.','Meeting report was not changed.','2026-11-30 14:00-15:00',
        'Discussion summary: Members discussed practice topics.')
    assert 'Agenda: Changed agenda' not in output

def location_rollback(p):
    (p/'locations.txt').chmod(0o444)
    output=readonly(p,'10\n2\nR005\nNew Room\n20\n3\nR001\nChanged Room\n50\n1\n0\n0\n',
        'Location was not added.','Location was not changed.','R001 - Library Room 101 | Room capacity: 30')
    assert 'R005 - ' not in output

def attendance_rollback(p):
    (p/'meeting_attendance.txt').chmod(0o444)
    readonly(p,'11\n6\nM002\nS001\nPRESENT\n6\nM001\nS002\nPRESENT\n2\nM001\n0\n0\n',
        'Attendance was not added.','Attendance was not changed.','Recorded present: 1 | Recorded absent: 1')

def history(p):
    has(run(p,'3\n4\nS002\nC001\nYES\n0\n0\n'),'Membership removed and saved.')
    has(run(p,'11\n2\nM001\n6\nM001\nS002\nPRESENT\n0\n0\n'),'S002 - Jordan Brooks | ABSENT','Meeting attendance updated.')
    has(run(p,'11\n2\nM001\n0\n0\n'),'Recorded present: 2 | Recorded absent: 0')

def capacity(p):
    path=p/'meetings.txt';path.write_text(path.read_text().replace('|10|Plan','|1|Plan'))
    readonly(p,'11\n6\nM001\nS002\nPRESENT\n0\n0\n','Meeting capacity reached.')

def rename(p):
    has(run(p,'10\n3\nR001\nRenamed room\n30\n0\n11\n2\nM001\n0\n0\n'),'Renamed room')
    has(run(p,'11\n2\nM001\n0\n0\n'),'Renamed room')

def corrupt(p,name,data):
    (p/name).write_text(data)
    readonly(p,'0\n','Startup stopped.')

def missing(p,name):
    (p/name).unlink()
    readonly(p,'0\n','Startup stopped.')

def full_meetings(p,overflow=False):
    total=101 if overflow else 100
    (p/'meetings.txt').write_text(''.join(f'M{i:03}|C001|R001|{date(2028,1,1)+timedelta(days=i)}|10:00|11:00|20|Agenda|||\n' for i in range(1,total+1)))
    readonly(p,'11\n4\n0\n0\n','Startup stopped.' if overflow else 'The meeting array is full.')

def full_locations(p,overflow=False):
    total=101 if overflow else 100
    (p/'locations.txt').write_text(''.join(f'R{i:03}|Room {i}|40\n' for i in range(1,total+1)))
    readonly(p,'10\n2\n0\n0\n','Startup stopped.' if overflow else 'The location array is full.')

def full_attendance(p,overflow=False):
    (p/'students.txt').write_text(''.join(f'S{i:03}|Student {i}\n' for i in range(1,101)))
    (p/'meetings.txt').write_text(''.join(f'M{i:03}|C001|R001|{date(2028,1,1)+timedelta(days=i)}|10:00|11:00|20|Agenda|||\n' for i in range(1,101)))
    with (p/'memberships.txt').open('a') as f: f.write('S011|C001\n')
    data=''.join(f'M{m:03}|S{s:03}|PRESENT\n' for m in range(1,101) for s in range(1,11))
    if overflow: data+='M001|S011|PRESENT\n'
    (p/'meeting_attendance.txt').write_text(data)
    readonly(p,'11\n6\nM001\nS011\nPRESENT\n0\n0\n','Startup stopped.' if overflow else 'The meeting attendance array is full.')

with tempfile.TemporaryDirectory(prefix='bowie-meeting-classes-') as tmp:
    classes=Path(tmp)
    build=subprocess.run([str(JDK/'javac'),'-Xlint:all','-d',str(classes)]+[str(f) for f in (ROOT/'src').glob('*.java')],capture_output=True,text=True)
    assert build.returncode==0 and not build.stderr,build.stderr
    check('room meeting attendance report restart',roundtrip)
    for start,end in [('14:15','14:45'),('13:00','14:30'),('14:30','15:30'),('13:00','17:00'),('14:00','15:00')]:
        check('overlap '+start+' '+end,lambda p,s=start,e=end: readonly(p,add(s,e),'already reserved'))
    check('adjacent before existing meeting',lambda p: boundary(p,'13:00','14:00'))
    check('adjacent after existing meetings',lambda p: boundary(p,'16:00','17:00'))
    check('another room at same time',lambda p: has(run(p,add('14:00','15:00',room='R002')),'Meeting scheduled and saved.'))
    check('another date at same time',lambda p: has(run(p,add('14:00','15:00',day='2026-12-01')),'Meeting scheduled and saved.'))
    check('update excludes own reservation',lambda p: has(run(p,'11\n5\nM001\nR001\n2026-11-30\n14:00\n15:00\n10\nSame slot\n0\n0\n'),'Meeting updated and saved.'))
    check('update cannot overlap another reservation',lambda p: readonly(p,'11\n5\nM001\nR001\n2026-11-30\n14:00\n15:30\n0\n0\n','already reserved'))
    for start,end in [('15:00','14:00'),('14:00','14:00'),('24:00','25:00'),('9:00','10:00'),('23:00','01:00')]:
        check('invalid times '+start+' '+end,lambda p,s=start,e=end: readonly(p,add(s,e),'Invalid times:'))
    check('invalid leap date',lambda p: readonly(p,add('10:00','11:00',day='2027-02-29'),'Invalid calendar date.'))
    for value in ['31','0','-2','abc','999999999999']:
        check('invalid meeting capacity '+value,lambda p,c=value: readonly(p,add('16:00','17:00',capacity=c),'capacity' if c in ['31','0','-2'] else 'positive whole number'))
    check('empty agenda',lambda p: readonly(p,add('16:00','17:00',agenda=''),'Agenda cannot be empty'))
    check('delimiter in agenda',lambda p: readonly(p,add('16:00','17:00',agenda='A|B'),'Agenda cannot be empty'))
    check('duplicate meeting ID',lambda p: readonly(p,'11\n4\nm001\n0\n0\n','Duplicate meeting ID.'))
    check('missing location',lambda p: readonly(p,add('10:00','11:00',room='R999'),'Location not found.'))
    check('room shrink blocked by reservations',lambda p: readonly(p,'10\n3\nR001\nLibrary\n9\n0\n0\n','cover all existing meeting and activity reservations'))
    check('room rename shared and persisted',rename)
    check('room writes rollback',location_rollback)
    check('meeting and report writes rollback',rollback)
    check('attendance writes rollback',attendance_rollback)
    check('attendance capacity',capacity)
    check('attendance requires member for new record',lambda p: readonly(p,'11\n6\nM001\nS003\n0\n0\n','not a member'))
    check('historical attendance survives membership removal',history)
    check('invalid attendance status',lambda p: readonly(p,'11\n6\nM001\nS001\nINVALID\n0\n0\n','Invalid attendance status.'))
    check('member denied meeting and room management',lambda p: readonly(p,'10\n11\n0\n','Access denied.',user='member',password='Member113!'))
    check('officer denied room management and other club report',lambda p: readonly(p,'10\n11\n2\nM002\n5\nM002\n6\nM002\n7\nM002\n0\n0\n','Access denied.',user='officer',password='Officer113!'))
    check('officer conflict checks hidden club reservations',lambda p: readonly(p,add('15:15','15:45'),'already reserved',user='officer',password='Officer113!'))
    check('mentor reads assigned reports but cannot edit',lambda p: readonly(p,'11\n2\nM001\n2\nM003\n4\n5\n6\n7\n0\n0\n','Discussion summary: Members discussed practice topics.','Access denied.',user='mentor',password='Mentor113!'))
    check('report validates blank text',lambda p: readonly(p,'11\n7\nM001\n\n0\n0\n','Invalid summary.'))
    check('report validates delimiter',lambda p: readonly(p,'11\n7\nM001\nSummary\nA|B\n0\n0\n','Invalid decisions.'))
    check('EOF during schedule entry',lambda p: readonly(p,'11\n4\nM004\nC001\nR001\n','Goodbye!'))
    for name in ['locations.txt','meetings.txt','meeting_attendance.txt']:
        check('missing '+name,lambda p,n=name: missing(p,n))
    for name,data in [
        ('locations.txt','R001|Name|0\n'),('locations.txt','R001|Name|30\nr001|Duplicate|30\n'),
        ('meetings.txt','M001|C001|R999|2026-11-30|14:00|15:00|10|Agenda|||\n'),
        ('meetings.txt','M001|C001|R001|2026-11-30|14:00|15:00|31|Agenda|||\n'),
        ('meetings.txt','M001|C001|R001|2026-11-30|14:00|15:00|10|Agenda|Partial||\n'),
        ('meetings.txt','M001|C001|R001|2026-11-30|14:00|15:00|10|Agenda|||\nM002|C002|R001|2026-11-30|14:30|15:30|10|Agenda|||\n'),
        ('meeting_attendance.txt','M999|S001|PRESENT\n'),
        ('meeting_attendance.txt','M001|S999|PRESENT\n'),
        ('meeting_attendance.txt','M001|S001|REGISTERED\n'),
        ('meeting_attendance.txt','M001|S001|PRESENT\nm001|s001|ABSENT\n')]:
        check('invalid '+name+' '+str(passed),lambda p,n=name,d=data: corrupt(p,n,d))
    check('meeting array full',full_meetings)
    check('meeting file overflow',lambda p: full_meetings(p,True))
    check('location array full',full_locations)
    check('location file overflow',lambda p: full_locations(p,True))
    check('attendance array full',full_attendance)
    check('attendance file overflow',lambda p: full_attendance(p,True))
print(f'\n{passed} meeting checks passed. Original project data unchanged.')
