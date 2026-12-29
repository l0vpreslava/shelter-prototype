#!/usr/bin/env python3
"""Ручная компоновка поведенческих UML-диаграмм; исходники моделей остаются в PUML."""
from pathlib import Path
from html import escape

ROOT = Path(__file__).parent

class Canvas:
    def __init__(self, width, height, title):
        self.parts = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">',
                      '<rect width="100%" height="100%" fill="white"/>',
                      '<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M 0 0 L 10 5 L 0 10 z" fill="#26333d"/></marker></defs>',
                      '<g font-family="Arial, sans-serif" fill="#192630" stroke="#26333d" stroke-width="2">']
        self.text(width / 2, 42, title, size=24, anchor='middle', bold=True)

    def text(self, x, y, text, size=18, anchor='start', bold=False):
        self.parts.append(f'<text x="{x}" y="{y}" font-size="{size}" text-anchor="{anchor}" stroke="none"'+ (' font-weight="bold"' if bold else '') +f'>{escape(text)}</text>')

    def rect(self, x, y, w, h, fill='white', radius=5):
        self.parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}"/>')

    def line(self, x1, y1, x2, y2, arrow=False, dashed=False):
        self.parts.append(f'<path d="M {x1} {y1} L {x2} {y2}" fill="none"'+ (' stroke-dasharray="7,6"' if dashed else '') + (' marker-end="url(#arrow)"' if arrow else '') + '/>')

    def path(self, points, arrow=True, dashed=False):
        d = ' '.join(('M' if i == 0 else 'L') + f' {x} {y}' for i, (x, y) in enumerate(points))
        self.parts.append(f'<path d="{d}" fill="none"'+ (' stroke-dasharray="7,6"' if dashed else '') + (' marker-end="url(#arrow)"' if arrow else '') + '/>')

    def box(self, x, y, w, h, lines, fill='#f4f7f8'):
        self.rect(x, y, w, h, fill)
        step = 24
        start = y + (h - len(lines) * step) / 2 + 18
        for i, line in enumerate(lines):
            self.text(x + w / 2, start + i * step, line, anchor='middle')

    def diamond(self, x, y, w, h, lines):
        self.parts.append(f'<path d="M {x+w/2} {y} L {x+w} {y+h/2} L {x+w/2} {y+h} L {x} {y+h/2} Z" fill="#f4f7f8"/>')
        for i, line in enumerate(lines):
            self.text(x+w/2, y+h/2-(len(lines)-1)*11+i*22+6, line, size=17, anchor='middle')

    def save(self, name):
        self.parts.append('</g></svg>')
        (ROOT / name).write_text('\n'.join(self.parts), encoding='utf-8')


def sequence():
    c = Canvas(1600, 1590, '05 · Слияние предметов: последовательность вызовов')
    xs = [120, 420, 810, 1180, 1460]
    for x, label in zip(xs[:4], ['Игрок', 'ShelterPrototype / InputAdapter', 'Inventory', 'Backpack']):
        c.box(x-125, 75, 250, 50, [label], '#eaf0f2')
        c.line(x, 125, x, 1540, dashed=True)
    def msg(a, b, y, label, ret=False):
        c.line(xs[a], y, xs[b], y, arrow=True, dashed=ret)
        c.text((xs[a]+xs[b])/2, y-9, label, size=16, anchor='middle')
    def selfcall(y, label):
        c.path([(810,y),(900,y),(900,y+25),(810,y+25)])
        c.text(915, y+18, label, size=16)
    msg(0,1,165,'touchUp(...)')
    msg(1,2,225,'drop(source, row, column)')
    selfcall(275,'canDrop(source, row, column)')
    msg(2,3,345,'isOpen(...) — для каждой клетки формы')
    msg(3,2,390,'true', True)
    selfcall(440,'targetsAt(source, row, column)')
    msg(2,3,510,'itemAt(...) — для каждой клетки формы')
    msg(3,2,555,'target', True)
    selfcall(610,'canMerge(source, target)')
    msg(2,3,680,'getPlacements(), isOpen(), itemAt()')
    msg(3,2,725,'цель совместима', True)
    selfcall(780,'targetsAt(...) и canMerge(...) повторно')
    selfcall(850,'merge(source, target)')
    selfcall(920,'canMerge(source, target)')
    c.box(xs[4] - 110, 975, 220, 50, ['ItemInstance'], '#eaf0f2')
    c.line(xs[4], 1025, xs[4], 1540, dashed=True)
    msg(2,4,1000,'«create» new ItemInstance(...)')
    msg(4,2,1050,'improved',True)
    msg(2,3,1115,'remove(source), remove(target)')
    msg(2,3,1185,'place(improved, targetRow, targetColumn)')
    msg(3,2,1230,'true', True)
    c.text(825, 1305, 'source удаляется также из finds, если он там находится', size=16)
    msg(2,1,1380,'true',True)
    msg(1,0,1460,'обновлённый рюкзак',True)
    c.save('05-sequence-merge.svg')


def activity():
    c = Canvas(1660, 1490, '08 · Перетаскивание предмета в рюкзак')
    c.parts.append('<circle cx="780" cy="90" r="12" fill="#26333d"/>')
    c.line(780,102,780,135,True)
    c.box(570,135,420,60,['Inventory.drop(source, row, column)'])
    c.line(780,195,780,230,True)
    c.diamond(550,230,460,100,['source принадлежит Inventory?'])
    c.text(795,352,'да',size=16)
    c.path([(1010,280),(1370,280),(1370,1210)],True)
    c.text(1050,270,'нет',size=16)
    c.line(780,330,780,375,True)
    c.box(480,375,600,80,['Для каждой занятой клетки формы:', 'Backpack.isOpen() проверяет границы и открытость'])
    c.line(780,455,780,490,True)
    c.diamond(565,490,430,100,['Все клетки доступны?'])
    c.path([(995,540),(1370,540)],False)
    c.text(1025,530,'нет',size=16)
    c.text(795,612,'да',size=16)
    c.line(780,590,780,635,True)
    c.box(480,635,600,70,['targetsAt(): уникальные пересекаемые предметы'])
    c.line(780,705,780,740,True)
    c.diamond(530,740,500,110,['Одна цель и canMerge(source, target)?'])
    c.path([(530,795),(250,795),(250,900)],True)
    c.text(390,783,'да',size=16)
    c.box(35,900,430,95,['merge(): новый предмет на месте цели', 'return true'])
    c.path([(250,995),(250,1350),(780,1350)],False)
    c.text(795,872,'нет',size=16)
    c.line(780,850,780,900,True)
    c.box(500,900,560,70,['Рассчитать finds и оружие после вытеснения'])
    c.line(780,970,780,1005,True)
    c.diamond(540,1005,480,100,['finds ≤ 10 и weapons ≤ 16?'])
    c.path([(1020,1055),(1370,1055)],False)
    c.text(1045,1045,'нет',size=16)
    c.line(780,1105,780,1150,True)
    c.text(795,1130,'да',size=16)
    c.box(500,1150,560,100,['Цели целиком переходят в finds;', 'place() или move() входящего предмета'])
    c.line(780,1250,780,1350,False)
    c.box(1170,1210,400,85,['return false', 'Состояние не изменяется'])
    c.path([(1370,1295),(1370,1350),(780,1350)],False)
    c.line(780,1350,780,1390,True)
    c.parts.append('<circle cx="780" cy="1410" r="16" fill="white"/><circle cx="780" cy="1410" r="10" fill="#26333d"/>')
    c.save('08-activity-drop.svg')


def states():
    c = Canvas(2000, 1550, '07 · Состояния игрового сеанса GameSession')
    # Рамка группирует фазы, из которых доступна пауза. H* обозначает возврат в сохранённую фазу.
    c.parts.append('<circle cx="110" cy="200" r="12" fill="#26333d"/>')
    c.box(165, 155, 250, 90, ['MENU'])
    c.line(122, 200, 165, 200, True)
    c.rect(540, 100, 1380, 920, '#ffffff', 18)
    c.text(565, 135, 'Активные фазы', bold=True)
    c.box(610, 190, 280, 90, ['EXPANDING'])
    c.box(1070, 190, 280, 90, ['PREPARING'])
    c.box(1530, 190, 280, 90, ['PLAYING'])
    c.line(415, 200, 610, 235, True)
    c.text(455, 190, 'start()', size=16)
    c.line(890, 235, 1070, 235, True)
    c.text(902, 220, 'confirmExpansion()', size=16)
    c.line(1350, 235, 1530, 235, True)
    c.text(1380, 220, 'startWave()', size=16)
    c.path([(1600, 280), (1600, 340), (1320, 340), (1320, 280)], True)
    c.text(1350, 335, 'волна завершена; снабжение', size=16)
    c.path([(1550, 280), (1550, 380), (820, 380), (820, 280)], True)
    c.text(850, 375, 'волна завершена; расширение', size=16)
    c.box(1500, 470, 340, 90, ['CHOOSING_TRAIT'])
    c.line(1670, 280, 1670, 470, True)
    c.text(1690, 375, 'уровень получен', size=16)
    c.path([(1500, 495), (1210, 495), (1210, 280)], True)
    c.text(1240, 480, 'confirmTrait(): снабжение', size=16)
    c.path([(1500, 530), (750, 530), (750, 280)], True)
    c.text(800, 515, 'confirmTrait(): расширение', size=16)
    c.path([(1840, 500), (1880, 500), (1880, 320), (1740, 320), (1740, 280)], True)
    c.text(1660, 315, 'бой продолжается', size=16)
    c.path([(1620, 560), (1620, 620), (1510, 620), (1510, 560)], True)
    c.text(1520, 650, 'ещё уровень', size=16)
    c.parts.append('<circle cx="680" cy="800" r="27" fill="white"/>')
    c.text(680, 807, 'H*', size=18, anchor='middle', bold=True)
    c.text(725, 807, 'сохранённая фаза', size=17)
    c.box(220, 650, 260, 100, ['PAUSED', 'pausedFromState'])
    c.path([(540, 700), (480, 700)], True)
    c.text(345, 630, 'pause()', size=16)
    c.path([(480, 810), (600, 810), (600, 800), (650, 800)], True)
    c.text(495, 795, 'resume()', size=16)
    c.path([(220, 700), (130, 700), (130, 245), (165, 220)], True)
    c.text(140, 470, 'menu()', size=16)
    c.box(690, 1180, 260, 90, ['GAME_OVER'])
    c.box(1430, 1180, 260, 90, ['VICTORY'])
    c.path([(1570, 1020), (1570, 1180)], True)
    c.text(1460, 1115, '[PLAYING и последняя волна]', size=16)
    c.path([(850, 1020), (820, 1180)], True)
    c.text(550, 1115, '[PLAYING и battle.isGameOver()]', size=16)
    c.path([(690, 1225), (650, 1225), (650, 1295), (95, 1295), (95, 245), (165, 210)], True)
    c.path([(1430, 1250), (1380, 1250), (1380, 1320), (70, 1320), (70, 230), (165, 210)], True)
    c.text(105, 1180, 'menu()', size=16)
    c.path([(950, 1220), (1030, 1220), (1030, 1060), (570, 1060), (570, 250), (610, 250)], True)
    c.path([(1430, 1200), (1320, 1200), (1320, 1090), (590, 1090), (590, 265), (610, 265)], True)
    c.text(1040, 1200, 'start() / Retry', size=16)
    c.box(350, 1340, 1320, 130, ['При завершении волны: сначала ожидающие Select Trait;',
          'затем расширение перед следующей волной или сразу снабжение.',
          'Поражение проверяется раньше победы и очереди улучшений.'], '#fff')
    c.save('07-session-states.svg')

sequence()
activity()
states()
