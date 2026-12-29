#!/usr/bin/env python3
"""Рисует три SVG по текущим исходникам схем. Нужна только стандартная библиотека."""
from html import escape
from pathlib import Path

ROOT = Path(__file__).parent


def start(width, height, title, subtitle):
    return [f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" role="img">',
            '<rect width="100%" height="100%" fill="white"/>',
            '<defs><marker id="hollow" markerWidth="16" markerHeight="16" refX="14" refY="8" orient="auto" markerUnits="userSpaceOnUse"><path d="M 1 1 L 14 8 L 1 15 Z" fill="white" stroke="#292929" stroke-width="1.7"/></marker><marker id="arrow" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto" markerUnits="userSpaceOnUse"><path d="M 1 1 L 10 6 L 1 11" fill="none" stroke="#292929" stroke-width="1.6"/></marker><marker id="diamond" markerWidth="18" markerHeight="14" refX="1" refY="7" orient="auto" markerUnits="userSpaceOnUse"><path d="M 1 7 L 8 1 L 15 7 L 8 13 Z" fill="#292929" stroke="#292929" stroke-width="1.4"/></marker></defs>',
            '<g font-family="DejaVu Sans, sans-serif" fill="#202020">',
            f'<text x="{width / 2:g}" y="47" text-anchor="middle" font-size="26" font-weight="bold">{escape(title)}</text>',
            f'<text x="{width / 2:g}" y="78" text-anchor="middle" font-size="16" fill="#454545">{escape(subtitle)}</text>']


def box(out, x, y, width, title, lines, stereotype='', abstract=False):
    header = 62 if stereotype else 43
    height = header + 16 + 27 * len(lines)
    out.append(f'<rect x="{x}" y="{y}" width="{width}" height="{height}" rx="2" fill="white" stroke="#292929" stroke-width="1.7"/>')
    if stereotype:
        out.append(f'<text x="{x + width / 2:g}" y="{y + 22}" text-anchor="middle" font-size="15">{escape(stereotype)}</text>')
    style = ' font-style="italic"' if abstract else ''
    out.append(f'<text x="{x + width / 2:g}" y="{y + header - 13}" text-anchor="middle" font-size="19" font-weight="bold"{style}>{escape(title)}</text>')
    out.append(f'<line x1="{x}" y1="{y + header}" x2="{x + width}" y2="{y + header}" stroke="#444" stroke-width="1.3"/>')
    for i, line in enumerate(lines):
        font_size = 15 if line == '+ getFinds(): List<ItemInstance>' else 18
        out.append(f'<text x="{x + 14}" y="{y + header + 25 + i * 27}" font-size="{font_size}">{escape(line)}</text>')
    return height


def edge(out, points, kind='arrow', dashed=False, start_marker=False):
    pts = ' '.join(f'{x},{y}' for x, y in points)
    dash = ' stroke-dasharray="8 6"' if dashed else ''
    end = f' marker-end="url(#{kind})"' if kind else ''
    begin = ' marker-start="url(#diamond)"' if start_marker else ''
    out.append(f'<polyline points="{pts}" fill="none" stroke="#292929" stroke-width="1.7" stroke-linejoin="round"{dash}{end}{begin}/>')


def label(out, x, y, text, anchor='middle'):
    out.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="15" fill="#303030" paint-order="stroke" stroke="white" stroke-width="5" stroke-linejoin="round">{escape(text)}</text>')


def save(name, out):
    out.extend(['</g>', '</svg>'])
    (ROOT / (name + '.svg')).write_text('\n'.join(out) + '\n', encoding='utf-8')


def hierarchy():
    out = start(1600, 980, 'Иерархия противников', 'Классы пакета org.l0vpre.shelter · снимок 07.12.2026')
    edge(out, [(480, 555), (480, 435), (800, 435), (800, 355)], 'hollow')
    edge(out, [(1120, 555), (1120, 435), (800, 435)], None)
    edge(out, [(480, 817), (480, 668)], 'hollow')
    box(out, 495, 115, 610, 'Enemy', ['− x, y, hp, speed: float', '+ update(delta: float, stopY: float): void', '+ attack(delta: float, stopY: float, barricade: Barricade): void', '+ takeDamage(damage: float): void', '+ getStopY(barricadeStopY: float): float', '+ getAttackInterval(): float'], '«abstract»', True)
    box(out, 180, 555, 600, 'MeleeEnemy', ['+ getStopY(barricadeStopY: float): float', '+ getAttackInterval(): float'])
    box(out, 820, 555, 600, 'RangedEnemy', ['+ getStopY(barricadeStopY: float): float', '+ getAttackInterval(): float', '+ getSpriteName(): String'])
    box(out, 180, 817, 600, 'BossEnemy', ['+ getSpriteName(): String', '+ getAttackDamage(): int'])
    save('02-enemy-hierarchy', out)


def strategies():
    out = start(1760, 800, 'Стратегии атаки', 'Пунктирная линия с пустым треугольником — реализация интерфейса')
    for x in (215, 655, 1095, 1535):
        edge(out, [(x, 512), (x, 400)], None, True)
    edge(out, [(215, 400), (1535, 400)], None, True)
    edge(out, [(880, 400), (880, 301)], 'hollow', True)
    box(out, 365, 115, 1030, 'AttackBehavior', ['+ attack(target: Enemy, enemies: List<Enemy>, damage: float,', '    originX: float, originY: float, range: float): void', '+ getEffectRadius(): float', '+ getCategory(): AttackCategory'], '«interface»')
    box(out, 20, 512, 390, 'SingleAttack', ['+ attack(...): void'])
    box(out, 460, 512, 390, 'AreaAttack', ['− radius: float', '+ attack(...): void'])
    box(out, 900, 512, 390, 'PierceAttack', ['+ STRIP_WIDTH: float {static}', '+ attack(...): void'])
    box(out, 1340, 512, 390, 'ConeAttack', ['− width: float', '− category: AttackCategory', '+ attack(...): void'])
    label(out, 880, 745, 'Полные сигнатуры операций приведены в интерфейсе; многоточие сокращает повтор.')
    save('03-attack-strategies', out)


def domain():
    out = start(1780, 1280, 'Основные классы предметной области', '«control» и «entity» — аналитические роли, а не аннотации Java')
    # Связи выводятся до прямоугольников, чтобы линии не перекрывали текст классов.
    for end, x, via in [(190, 188, 325), (530, 528, 305), (870, 868, 285), (1210, 1208, 265), (1550, 1548, 245)]:
        edge(out, [(890, 237), (890, via), (x, via), (x, 345)], 'arrow')
        label(out, x + 8, 333, '0..1', 'start')
    edge(out, [(528, 455), (528, 540), (160, 540), (160, 625)], 'arrow')
    edge(out, [(528, 455), (528, 625)], 'arrow')
    edge(out, [(868, 477), (868, 625)], None, start_marker=True)
    edge(out, [(868, 757), (868, 810), (1110, 810), (1110, 905)], None, start_marker=True)
    edge(out, [(1260, 960), (1360, 960)], 'arrow')
    edge(out, [(1018, 460), (1030, 460), (1030, 500), (1710, 500), (1710, 930), (1670, 930)], 'arrow')
    edge(out, [(1515, 1015), (1515, 1112), (1210, 1112), (1210, 1140)], 'arrow')
    edge(out, [(1050, 1190), (850, 1190)], 'arrow')
    for x, y, t in [(177, 612, '1'), (538, 612, '0..*'), (878, 612, '1'),
                    (1120, 895, '0..*'), (1349, 950, '1'), (1680, 920, '0..10'),
                    (1223, 1130, '1'), (862, 1180, '0..1')]:
        label(out, x, y, t, 'start')
    box(out, 690, 105, 400, 'GameSession', ['− state: State', '+ startWave(): boolean'], '«control»')
    box(out, 40, 345, 300, 'WaveController', ['− spawned: int', '+ update(delta, spawnY): void'], '«control»')
    box(out, 378, 345, 300, 'Battle', ['− enemies: ArrayList<Enemy>', '+ update(delta: float): void'], '«control»')
    box(out, 718, 345, 300, 'Inventory', ['− backpack: Backpack', '+ getFinds(): List<ItemInstance>'], '«control»')
    box(out, 1058, 345, 300, 'RunProgress', ['− xp: double', '− gold: int'], '«entity»')
    box(out, 1398, 345, 300, 'SupplyController', ['− random: Random', '+ addFinds(inventory): void'], '«control»')
    box(out, 10, 625, 300, 'Barricade', ['− hp: int', '+ takeDamage(damage): void'], '«entity»')
    box(out, 378, 625, 300, 'Enemy', ['− hp: float', '+ takeDamage(damage): void'], '«abstract»', True)
    box(out, 718, 625, 300, 'Backpack', ['− open: boolean[][]', '+ getWeaponCount(): int'], '«entity»')
    box(out, 960, 905, 300, 'Placement', ['+ item(): ItemInstance', '+ row(): int  ·  column(): int'], '«record»')
    box(out, 1360, 905, 310, 'ItemInstance', ['− quality: int', '− definition: ItemDefinition'], '«entity»')
    box(out, 1050, 1140, 320, 'ItemDefinition', ['− attack: AttackBehavior'], '«entity»')
    box(out, 520, 1140, 330, 'AttackBehavior', ['+ attack(...): void'], '«interface»')
    save('04-domain-classes', out)


if __name__ == '__main__':
    hierarchy()
    strategies()
    domain()
