# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.2.2] - 2027-01-01

### Changed
- **New package name: `app.mirror.outfits`.** The old one, `app.mirror`, is taken by another app on Google Play. Android treats this version as a separate app: it installs next to the old one and starts with an empty wardrobe.

**To move your wardrobe:** update the old app to [1.2.1](https://github.com/bigdevwhale/mirror/releases/tag/v1.2.1), open its settings and choose «save to a file» under «Wardrobe copy». In the new app tap «I have a wardrobe copy» on the first screen, or «restore» in the settings, and pick that file. Check that everything is there before you remove the old app.

<!-- tg
У «Зеркальца» новое имя пакета: старое в Google Play занято другим приложением
Эта версия ставится рядом со старой, и шкаф в ней пустой
Чтобы перенести вещи, обнови старое приложение до 1.2.1 и в настройках нажми «сохранить в файл». В новом на первом экране выбери «у меня есть копия шкафа» и укажи этот файл
Старое приложение удаляй, только когда проверишь, что всё на месте
-->

## [1.2.1] - 2027-01-01

### Added
- **The wardrobe copy.** Settings → «save to a file» puts all things, photos, the diary and the gallery into one file. «Restore» brings them back, on this phone or another one.

The next version gets a new package name, and Android will treat it as a separate app. Save a copy in this version to move your wardrobe there.

<!-- tg
В настройках появилась копия шкафа: вещи, фото и летопись сохраняются в один файл, и его можно восстановить на другом телефоне
Следующая версия выйдет с новым именем пакета, и телефон поставит её как отдельное приложение
Поэтому обнови «Зеркальце» и сохрани копию, чтобы потом перенести шкаф
-->

## [1.2.0] - 2026-12-28

### Added
- **A shelf for jewellery and small things (#11).** Accessories no longer share one with the shoes. The new shelf can be renamed and other kinds moved to it, like the rest.
- **Sizes (#9) and your own tags (#10)** on every thing. «Sort out» filters by them, and the search finds them.
- **Search in «What are you wearing?» (#16)**, through every kind of thing at once.
- **The photo of the day from the gallery (#7, #15)**, for days gone by too.
- **A look or a photo can be taken out of the diary (#13).** The things stay in the wardrobe.
- **The picture can be turned and scaled while adding a thing (#8)**, not only afterwards.

### Changed
- **Every new tag starts clean (#14).** «Same as the last» copies all the marks of the thing before.

### Fixed
- The button «wear the same» on a day's page was cut to its first letters (#7).

<!-- tg
У украшений и мелочей теперь своя полка, а вещам можно указать размер и свои метки и отбирать по ним
В «Что на тебе сегодня?» появился поиск, а фото образа можно взять из галереи, даже за прошедший день
Образ дня можно убрать из летописи, а картинку вещи – повернуть сразу при добавлении
Бирка новой вещи начинается чистой. Нужны те же отметки – нажми «как у прошлой»
-->

## [1.1.1] - 2026-12-23

- While you pick what you wear, every thing in the mirror shows its own photo: a skirt no longer repeats the sweater picked before it.
- The look of the week can be swapped until the week ends: tap its portrait in the gallery and pick another day.

<!-- tg
«Свет мой зеркальце» 1.1.1.
Когда выбираешь, что на тебе сегодня, каждая вещь в зеркале показывает своё фото: юбка больше не превращается во второй свитер.
Образ недели можно сменить, пока неделя не кончилась: нажми на портрет в галерее и выбери другой день.
-->

## [1.1.0] - 2026-12-21

- The wardrobe header says how many things are shown out of all («25 of 36 · show all») when a selection hides some; a tap shows everything.
- A thing can have several «when to wear» at once, built-in and your own.
- Built-in kinds, occasions and places you don't need can be hidden in «My lists».
- Shelves follow kinds: outerwear, dresses and tops on the rail, bottoms on the shelf, shoes and small things below. Move any kind to another shelf and rename the shelves.
- Your own wardrobe sections, such as «Every day», «The far corner» or «Summer», as tabs under the shelves. A section put away «not now» stays out of sight and out of the mirror's suggestions until you open it.

<!-- tg
«Свет мой зеркальце» 1.1.0.
У вещи теперь может быть несколько сезонов, а лишние пункты в списках можно скрыть.
Полки разложены по видам вещей, и их можно переставить и переименовать. Ещё появились свои отделы шкафа: например, «На каждый день» или «Лето», которое до тепла спрятано.
Под заголовком шкафа теперь видно, сколько вещей показано из всех, если часть скрыта фильтром.
-->

## [1.0.0] - 2026-12-20

- A wardrobe of your own clothes: photograph things or pick several photos at once, and the background is cut away. Every thing has a place where it is kept, a kind and a season; add your own places, kinds and occasions with icons.
- Search, filters and ready-made selections: for the weather, forgotten, out of season, in the wash and lent out.
- The tag of each thing: wears, last worn, cost per wear, wears by month; lend, wash, let go; turn and resize the picture.
- The talking mirror: morning weather, «What to wear?», «A year ago?», a daily wish, a photo of the day.
- The diary: a cross-stitched calendar with monthly and yearly totals.
- The gallery of weekly portraits and the mirror's frame with gems for achievements.
- The trunk: the mirror packs for a trip by days and weather; add or take out things yourself.
- A short hint from the mirror the first time you open each screen.

<!-- tg
«Свет мой зеркальце» 1.0.0 – первая версия.
Фотографируешь свои вещи, а зеркальце помнит, что и когда ты носишь, подсказывает, что надеть по погоде, и собирает чемодан в дорогу.
-->
