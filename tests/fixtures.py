"""Restore the original test scenario in TEMPORARY copies, never in project data."""
from pathlib import Path


def prepare_fixture(folder):
    removals = {
        'clubs.txt': {'CD01'},
        'meetings.txt': {'MX01'},
        'meeting_attendance.txt': {'MX01'},
        'mentor_feedback.txt': {'FB003'},
    }
    for name, ids in removals.items():
        file = folder / name
        lines = file.read_text().splitlines()
        file.write_text(''.join(line + '\n' for line in lines if line.split('|')[0] not in ids))
    file = folder / 'elections.txt'
    lines = []
    for line in file.read_text().splitlines():
        fields = line.split('|')
        if fields[0] == 'E' and fields[1] == 'E001': fields[-1] = 'DRAFT'
        if fields[0] == 'C' and fields[2] in ('P001', 'P002'): fields[-1] = '0'
        if fields[0] == 'V' and fields[1] in ('P001', 'P002'): continue
        lines.append('|'.join(fields))
    file.write_text('\n'.join(lines) + '\n')
