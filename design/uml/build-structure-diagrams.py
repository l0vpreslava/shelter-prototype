#!/usr/bin/env python3
from pathlib import Path
from html import escape
P=Path(__file__).parent

def start(w,h,title,subtitle=''):
 return [f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img"><title>{escape(title)}</title><rect width="100%" height="100%" fill="white"/><defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M 0 0 L 10 5 L 0 10 z" fill="#253142"/></marker></defs><style>text{{font-family:Arial,sans-serif;fill:#1e2936;font-size:19px}} .title{{font-size:30px;font-weight:bold}} .small{{font-size:17px}} .box{{fill:white;stroke:#253142;stroke-width:2}} .link{{fill:none;stroke:#253142;stroke-width:2}} .dash{{stroke-dasharray:7 5}}</style>',text(55,55,title,'title'),text(55,85,subtitle,'small')]
def text(x,y,s,cls='',anchor='start'):
 return f'<text x="{x}" y="{y}" class="{cls}" text-anchor="{anchor}">{escape(s)}</text>'
def rect(x,y,w,h,rx=0): return f'<rect class="box" x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}"/>'
def path(d,arrow=False,dash=False): return f'<path class="link {"dash" if dash else ""}" d="{d}" {"marker-end=\"url(#arrow)\"" if arrow else ""}/>'
def save(name,lines): (P/(name+'.svg')).write_text('\n'.join(lines+['</svg>']),encoding='utf8')
# Use cases
s=start(1500,1400,'Диаграмма вариантов использования','Один внешний актор; автоматический бой запускается игроком')
s += [rect(480,115,950,1230),text(520,151,'Shelter Prototype'), '<circle class="box" cx="215" cy="620" r="24"/>',path('M215 644 V715 M175 671 H255 M215 715 L180 765 M215 715 L250 765'),text(215,805,'Игрок',anchor='middle')]
cases=['Начать забег','Подготовить инвентарь: перенос и слияние','Обновить находки (Refresh)','Расширить инвентарь (Expand)','Начать автоматическую волну','Применить Pulse','Выбрать и подтвердить trait','Пауза / выход в меню','Посмотреть результат и рекорд','Начать заново']
for i,t in enumerate(cases):
 y=220+i*112;s += [path(f'M255 670 L 610 {y}'),f'<ellipse class="box" cx="960" cy="{y}" rx="350" ry="37"/>',text(960,y+7,t,anchor='middle')]
save('01-use-cases',s)
# Communication
s=start(1600,1120,'Диаграмма коммуникации: слияние','Сценарий: источник в находках, цель размещена в рюкзаке')
for x,y,w,label in [(55,180,350,'ui : ShelterPrototype / InputAdapter'),(450,180,300,'inventory : Inventory'),(930,180,280,'backpack : Backpack'),(1270,180,280,'improved : ItemInstance')]: s += [rect(x,y,w,70),text(x+w/2,y+42,label,'small',anchor='middle')]
s += [path('M405 215 H450',True),text(427,199,'1',anchor='middle'),path('M750 215 H930',True),text(840,199,'1.1.1 · 1.1.2.1',anchor='middle'),text(840,244,'1.2.3 · 1.2.5 · 1.2.6','small',anchor='middle'),path('M525 180 V145 H675 V180',True),text(600,137,'1.1 · 1.2 · 1.2.1','small',anchor='middle'),path('M600 250 V285 H1410 V250',True),text(1040,280,'1.2.2',anchor='middle')]
lines=['1   ui → inventory: drop(source, row, column)', '1.1   inventory → inventory: canDrop(source, row, column)', '1.1.1   inventory → backpack: isOpen(...) для клеток', '1.1.2   inventory → inventory: targetsAt(...) через itemAt(...), затем canMerge(...)', '1.1.2.1   inventory → backpack: getPlacements(), isOpen(...), itemAt(...)', '1.2   inventory → inventory: повторные targetsAt(...) и canMerge(...), затем merge(...)', '1.2.1   inventory → inventory: повторный canMerge(source, target)', '1.2.2   inventory → improved: new ItemInstance(definition, quality + 1)', '1.2.3   inventory → backpack: remove(source)', '1.2.4   inventory: finds.remove(source)', '1.2.5   inventory → backpack: remove(target)', '1.2.6   inventory → backpack: place(improved, ...); drop возвращает true']
s += [rect(55,320,1490,690),text(85,365,'Нумерация сообщений в порядке вызовов')]
for i,t in enumerate(lines): s.append(text(85,415+i*47,t))
s += [text(85,1060,'Условия: предметы одного типа и качества; целевое качество ниже максимального.', 'small')]
save('06-communication-merge',s)
# packages
s=start(1600,980,'Диаграмма модулей и пакетов','Три модуля Gradle; группы внутри core не являются Java-пакетами')
for x,y,w,h,title in [(65,165,360,195,':lwjgl3'),(65,565,360,195,':android'),(650,165,870,610,':core')]:
 s += [rect(x,y,w,h),rect(x,y-38,190,38),text(x+18,y-12,title)]
s += [text(90,212,'org.l0vpre.shelter.lwjgl3'),text(90,252,'Lwjgl3Launcher'),text(90,285,'DesktopDevPrototype'),text(90,612,'org.l0vpre.shelter.android'),text(90,652,'AndroidLauncher'),text(685,212,'org.l0vpre.shelter — один пакет')]
for x,y,lines in [(690,260,['UI и записи','ShelterPrototype · RecordStore']),(1080,260,['Состояние сессии','GameSession · RunProgress']),(690,490,['Инвентарь','Inventory · Backpack']),(1080,490,['Бой и волны','Battle · WaveController'])]:
 s += [rect(x,y,350,140,8),text(x+20,y+48,lines[0]),text(x+20,y+88,lines[1],'small'),text(x+20,y+118,'«логическая группа»','small')]
s += [path('M425 255 H650',True,True),text(500,239,'depends on','small'),path('M425 655 H650',True,True),text(500,639,'depends on','small')]
save('09-modules-packages',s)
# deployment
s=start(1600,1000,'Диаграмма развёртывания','Локальное приложение: desktop и Android; сетевого сервера нет')
for x,title in [(55,'Рабочий компьютер'),(830,'Устройство Android')]: s += [rect(x,160,710,730),text(x+30,200,title)]
s += [rect(90,245,640,270),text(115,282,'«execution environment» JVM 17 + LWJGL3'),rect(120,320,300,100),text(140,355,'«artifact»'),text(140,388,'Lwjgl3Launcher + core'),rect(470,320,225,100),text(490,355,'«artifact»'),text(490,388,'PNG + JSON'),path('M420 370 H470',True),rect(120,555,575,90),text(140,590,'«local storage» Preferences'),text(140,622,'RecordStore'),text(140,675,'Локальное хранение, не СУБД','small'),path('M270 420 V555',True),rect(120,690,575,145),text(145,728,'Только режим desktop --dev'),text(145,764,'DesktopDevPrototype → Aseprite + исходники'),text(145,800,'Отслеживание и перезагрузка графики','small')]
s += [rect(865,245,640,270),text(890,282,'«execution environment» Android + libGDX'),rect(895,320,310,100),text(915,355,'«artifact»'),text(915,388,'AndroidLauncher + core'),rect(1250,320,220,100),text(1270,355,'«artifact»'),text(1270,388,'PNG + JSON'),path('M1205 370 H1250',True),rect(895,555,575,90),text(915,590,'«local storage» Preferences'),text(915,622,'RecordStore'),text(915,675,'Локальное хранение, не СУБД','small'),path('M1050 420 V555',True),text(895,735,'Android: ресурсы включены в приложение;', 'small'),text(895,765,'Aseprite и отслеживание изменений не запускаются.', 'small')]
save('10-deployment',s)
