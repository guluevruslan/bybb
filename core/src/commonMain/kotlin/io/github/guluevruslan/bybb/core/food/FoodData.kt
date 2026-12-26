package io.github.guluevruslan.bybb.core.food

/**
 * The built-in products. One line is one product:
 * key | name ru | name en | kcal | protein | fat | carbohydrates (all for 100 g) | usual units | search words.
 * A state after ";" in a name ("Гречка;варёная") is a separate word. Units are "name:grams" joined by ";".
 *
 * Numbers come from USDA FoodData Central, SR Legacy (public domain, CC0). Dairy products sold by their
 * fat content and salted herring have the usual numbers of their packages.
 */
internal object FoodData {
    val eggsDairy = """
egg|Яйцо куриное|Egg|143|12.6|9.5|0.7|piece:55|яйца
egg-boiled|Яйцо;варёное|Egg;boiled|155|12.6|10.6|1.1|piece:50|яйца вкрутую всмятку
egg-white|Яичный белок|Egg white|52|10.9|0.2|0.7|piece:33|яйцо
egg-yolk|Яичный желток|Egg yolk|322|15.9|26.5|3.6|piece:17|яйцо
egg-quail|Яйцо перепелиное|Quail egg|158|13.1|11.1|0.4|piece:10|яйца
milk-05|Молоко 0,5%|Milk, 0.5%|35|3|0.5|4.9|glass:200|обезжиренное
milk-15|Молоко 1,5%|Milk, 1.5%|45|3|1.5|4.8|glass:200|
milk-25|Молоко 2,5%|Milk, 2.5%|53|3|2.5|4.7|glass:200|
milk-32|Молоко 3,2%|Milk, 3.2%|60|3|3.2|4.7|glass:200|цельное whole
milk-goat|Молоко козье|Goat milk|69|3.6|4.1|4.5|glass:200|
milk-powder|Молоко сухое|Milk powder|496|26.3|26.7|38.4|tbsp:10|
kefir-1|Кефир 1%|Kefir, 1%|40|3|1|4|glass:200|
kefir-25|Кефир 2,5%|Kefir, 2.5%|53|2.9|2.5|4|glass:200|
kefir-32|Кефир 3,2%|Kefir, 3.2%|59|2.9|3.2|4|glass:200|
ryazhenka|Ряженка 4%|Ryazhenka, 4%|67|2.8|4|4.2|glass:200|baked milk
prostokvasha|Простокваша 2,5%|Soured milk, 2.5%|53|2.9|2.5|4.1|glass:200|
buttermilk|Пахта|Buttermilk|40|3.3|1.1|4.8|glass:200|
yogurt-plain|Йогурт натуральный|Plain yogurt|61|3.5|3.2|4.7|gram:1|без сахара
yogurt-lowfat|Йогурт натуральный;нежирный|Plain yogurt;low fat|63|5.2|1.6|7|gram:1|
yogurt-greek|Йогурт греческий|Greek yogurt|97|9|5|4|gram:1|
yogurt-greek-low|Йогурт греческий;нежирный|Greek yogurt;low fat|73|9.9|1.9|3.9|gram:1|
curd-0|Творог обезжиренный|Curd, fat free|85|18|0.5|2.5|gram:1|tvorog cottage 0%
curd-5|Творог 5%|Curd, 5%|121|17|5|2|gram:1|tvorog cottage
curd-9|Творог 9%|Curd, 9%|159|16.5|9|2|gram:1|tvorog cottage
cottage-cheese|Творог зернёный|Cottage cheese|98|11.1|4.3|3.4|gram:1|в сливках
sour-cream-10|Сметана 10%|Sour cream, 10%|115|3|10|3|tbsp:20|
sour-cream-15|Сметана 15%|Sour cream, 15%|158|2.6|15|3|tbsp:20|
sour-cream-20|Сметана 20%|Sour cream, 20%|203|2.5|20|3|tbsp:20|
cream-10|Сливки 10%|Cream, 10%|119|3|10|4.5|tbsp:15|для кофе
cream-20|Сливки 20%|Cream, 20%|195|3|19.1|3.7|tbsp:15|
cream-33|Сливки 35%|Heavy cream|340|2.8|36.1|2.8|tbsp:15|для взбивания
butter|Масло сливочное|Butter|717|0.8|81.1|0.1|tsp:5;tbsp:14|
butter-ghee|Масло топлёное|Ghee|900|0|100|0|tsp:5;tbsp:13|гхи
cheese-gouda|Сыр гауда|Gouda cheese|356|24.9|27.4|2.2|slice:20|твёрдый российский голландский
cheese-cheddar|Сыр чеддер|Cheddar cheese|410|24.2|33.8|2.1|slice:20|твёрдый
cheese-edam|Сыр эдам|Edam cheese|357|25|28.6|1.4|slice:20|голландский твёрдый
cheese-swiss|Сыр швейцарский|Swiss cheese|393|27|31|1.4|slice:20|эмменталь твёрдый
cheese-tilsit|Сыр тильзитер|Tilsit cheese|340|24.4|26|1.9|slice:20|российский полутвёрдый
cheese-parmesan|Сыр пармезан|Parmesan cheese|392|35.8|25|3.2|tbsp:5|
cheese-mozzarella|Сыр моцарелла|Mozzarella cheese|299|22.2|22.1|2.4|gram:1|
cheese-feta|Сыр фета|Feta cheese|265|14.2|21.5|3.9|gram:1|брынза
cheese-brie|Сыр бри|Brie cheese|334|20.8|27.7|0.5|gram:1|
cheese-camembert|Сыр камамбер|Camembert cheese|300|19.8|24.3|0.5|gram:1|
cheese-blue|Сыр с голубой плесенью|Blue cheese|353|21.4|28.7|2.3|gram:1|дорблю горгонзола рокфор
cheese-goat|Сыр козий мягкий|Soft goat cheese|264|18.5|21.1|0|gram:1|
cheese-ricotta|Рикотта|Ricotta|150|7.5|10.2|7.3|gram:1|сыр
cheese-cream|Сыр сливочный|Cream cheese|350|6.2|34.4|5.5|tbsp:20|творожный филадельфия
"""

    val grains = """
buckwheat-dry|Гречка;сухая|Buckwheat;dry|346|11.7|2.7|75|gram:1|крупа гречневая
buckwheat|Гречка;варёная|Buckwheat;cooked|92|3.4|0.6|19.9|gram:1|каша гречневая
rice-dry|Рис белый;сухой|White rice;dry|365|7.1|0.7|80|gram:1|
rice|Рис белый;варёный|White rice;cooked|130|2.7|0.3|28.2|gram:1|
rice-brown-dry|Рис бурый;сухой|Brown rice;dry|367|7.5|3.2|76.2|gram:1|коричневый
rice-brown|Рис бурый;варёный|Brown rice;cooked|123|2.7|1|25.6|gram:1|коричневый
rice-wild|Рис дикий;варёный|Wild rice;cooked|101|4|0.3|21.3|gram:1|
oats-dry|Овсяные хлопья;сухие|Oats;dry|371|13.7|6.9|68.2|gram:1|овсянка геркулес
oatmeal|Овсянка на воде|Oatmeal with water|71|2.5|1.5|12|gram:1|каша овсяная геркулес
oat-bran|Отруби овсяные|Oat bran|246|17.3|7|66.2|tbsp:7|
wheat-bran|Отруби пшеничные|Wheat bran|216|15.6|4.2|64.5|tbsp:4|
bulgur-dry|Булгур;сухой|Bulgur;dry|342|12.3|1.3|75.9|gram:1|
bulgur|Булгур;варёный|Bulgur;cooked|83|3.1|0.2|18.6|gram:1|
couscous-dry|Кускус;сухой|Couscous;dry|376|12.8|0.6|77.4|gram:1|
couscous|Кускус;готовый|Couscous;cooked|112|3.8|0.2|23.2|gram:1|
quinoa-dry|Киноа;сухая|Quinoa;dry|368|14.1|6.1|64.2|gram:1|
quinoa|Киноа;варёная|Quinoa;cooked|120|4.4|1.9|21.3|gram:1|
millet-dry|Пшено;сухое|Millet;dry|378|11|4.2|72.8|gram:1|пшённая
millet|Пшено;варёное|Millet;cooked|119|3.5|1|23.7|gram:1|пшённая каша
barley-dry|Перловка;сухая|Pearl barley;dry|352|9.9|1.2|77.7|gram:1|ячневая
barley|Перловка;варёная|Pearl barley;cooked|123|2.3|0.4|28.2|gram:1|перловая каша
semolina-dry|Манная крупа;сухая|Semolina;dry|360|12.7|1.1|72.8|tbsp:15|манка
semolina|Манная каша на воде|Semolina porridge with water|53|1.8|0.3|10.9|gram:1|манка
corn-grits|Кукурузная каша на воде|Corn porridge with water|65|1.2|0.4|13.9|gram:1|мамалыга полента
cornmeal|Кукурузная крупа;сухая|Cornmeal;dry|362|8.1|3.6|76.9|gram:1|полента
pasta-dry|Макароны;сухие|Pasta;dry|371|13|1.5|74.7|gram:1|спагетти паста
pasta|Макароны;варёные|Pasta;cooked|158|5.8|0.9|30.9|gram:1|спагетти паста
pasta-whole-dry|Макароны цельнозерновые;сухие|Whole wheat pasta;dry|352|13.9|2.9|73.4|gram:1|спагетти
pasta-whole|Макароны цельнозерновые;варёные|Whole wheat pasta;cooked|149|6|1.7|30.1|gram:1|спагетти
egg-noodles|Лапша яичная;варёная|Egg noodles;cooked|138|4.5|2.1|25.2|gram:1|
rice-noodles|Лапша рисовая;варёная|Rice noodles;cooked|108|1.8|0.2|24|gram:1|фунчоза
soba|Лапша гречневая;варёная|Soba noodles;cooked|99|5.1|0.1|21.4|gram:1|соба
flour|Мука пшеничная|Wheat flour|364|10.3|1|76.3|tbsp:25|
flour-whole|Мука цельнозерновая|Whole wheat flour|340|13.2|2.5|72|tbsp:25|
flour-rye|Мука ржаная|Rye flour|349|10.9|1.5|75.4|tbsp:25|
starch-corn|Крахмал кукурузный|Corn starch|381|0.3|0.1|91.3|tbsp:10|
"""

    val meat = """
chicken-breast-raw|Куриная грудка;сырая|Chicken breast;raw|120|22.5|2.6|0|gram:1|филе курица
chicken-breast|Куриная грудка;запечённая|Chicken breast;roasted|165|31|3.6|0|gram:1|филе курица варёная
chicken-thigh-raw|Куриное бедро без кожи;сырое|Chicken thigh, no skin;raw|121|19.7|4.1|0|gram:1|курица
chicken-thigh|Куриное бедро без кожи;запечённое|Chicken thigh, no skin;roasted|179|24.8|8.2|0|gram:1|курица
chicken-leg-skin|Куриный окорочок с кожей;запечённый|Chicken leg with skin;roasted|184|24|9|0|gram:1|курица ножка
chicken-drumstick|Куриная голень с кожей;запечённая|Chicken drumstick with skin;roasted|191|23.4|10.2|0|piece:60|курица ножка
chicken-wings|Куриные крылья;запечённые|Chicken wings;roasted|254|23.8|16.9|0|piece:35|курица крылышки
chicken-boiled|Курица без кожи;варёная|Chicken, no skin;boiled|177|27.3|6.7|0|gram:1|
chicken-roast|Курица с кожей;запечённая|Chicken with skin;roasted|239|27.3|13.6|0|gram:1|гриль
chicken-mince|Фарш куриный;сырой|Ground chicken;raw|143|17.4|8.1|0|gram:1|
chicken-liver-raw|Печень куриная;сырая|Chicken liver;raw|119|16.9|4.8|0.7|gram:1|печёнка
chicken-liver|Печень куриная;тушёная|Chicken liver;stewed|167|24.5|6.5|0.9|gram:1|печёнка
chicken-hearts|Сердечки куриные;варёные|Chicken hearts;boiled|185|26.4|7.9|0.1|gram:1|
chicken-gizzards|Желудки куриные;варёные|Chicken gizzards;boiled|154|30.4|2.7|0|gram:1|
turkey-breast-raw|Грудка индейки;сырая|Turkey breast;raw|114|23.3|2.3|0|gram:1|филе
turkey-breast|Грудка индейки;запечённая|Turkey breast;roasted|147|30.1|2.1|0|gram:1|филе
turkey-thigh|Бедро индейки;запечённое|Turkey thigh;roasted|159|25.1|6.2|0.5|gram:1|
turkey-mince-raw|Фарш из индейки;сырой|Ground turkey;raw|148|19.7|7.7|0|gram:1|
turkey-mince|Фарш из индейки;жареный|Ground turkey;cooked|203|27.4|10.4|0|gram:1|
duck|Утка с кожей;запечённая|Duck with skin;roasted|337|19|28.4|0|gram:1|
goose|Гусь без кожи;запечённый|Goose, no skin;roasted|238|29|12.7|0|gram:1|
beef-lean-raw|Говядина постная;сырая|Lean beef;raw|130|20.8|4.5|0|gram:1|мякоть
beef-stewed|Говядина;тушёная|Beef;stewed|214|34.7|7.4|0|gram:1|варёная
beef-roast|Говядина;запечённая|Beef;roasted|174|27.5|6.2|0|gram:1|ростбиф
beef-tenderloin|Говяжья вырезка;жареная|Beef tenderloin;grilled|200|29|8.4|0|gram:1|стейк
beef-steak|Стейк рибай;жареный|Ribeye steak;grilled|234|27.9|12.7|0|gram:1|говядина
beef-mince-raw|Фарш говяжий 10%;сырой|Ground beef, 10% fat;raw|176|20|10|0|gram:1|
beef-mince-20|Фарш говяжий 20%;сырой|Ground beef, 20% fat;raw|254|17.2|20|0|gram:1|
beef-liver-raw|Печень говяжья;сырая|Beef liver;raw|135|20.4|3.6|3.9|gram:1|печёнка
beef-liver|Печень говяжья;жареная|Beef liver;fried|175|26.5|4.7|5.2|gram:1|печёнка
beef-tongue|Язык говяжий;варёный|Beef tongue;boiled|284|19.3|22.3|0|gram:1|
beef-heart|Сердце говяжье;варёное|Beef heart;boiled|165|28.5|4.7|0.1|gram:1|
veal|Телятина;запечённая|Veal;roasted|196|31.9|6.6|0|gram:1|
veal-mince|Фарш из телятины;сырой|Ground veal;raw|197|18.6|13.1|0|gram:1|
pork-tenderloin-raw|Свиная вырезка;сырая|Pork tenderloin;raw|109|20.9|2.2|0|gram:1|
pork-tenderloin|Свиная вырезка;запечённая|Pork tenderloin;roasted|143|26.2|3.5|0|gram:1|
pork-loin|Свинина, корейка;запечённая|Pork loin;roasted|248|27.1|14.7|0|gram:1|карбонад
pork-shoulder|Свинина, лопатка;запечённая|Pork shoulder;roasted|292|23.3|21.4|0|gram:1|шея шашлык
pork-ribs|Свиные рёбра;запечённые|Pork ribs;roasted|361|20.9|30.9|0|gram:1|рёбрышки
pork-mince-raw|Фарш свиной;сырой|Ground pork;raw|263|16.9|21.2|0|gram:1|
pork-liver|Печень свиная;тушёная|Pork liver;stewed|165|26|4.4|3.8|gram:1|печёнка
pork-belly|Свиная грудинка;сырая|Pork belly;raw|518|9.3|53|0|gram:1|
lard-salted|Сало солёное|Salted pork fat|748|5|80.5|0|slice:15|шпик
lamb-leg|Баранина, нога;запечённая|Lamb leg;roasted|191|28.3|7.7|0|gram:1|ягнёнок
lamb-mince|Фарш из баранины;сырой|Ground lamb;raw|282|16.6|23.4|0|gram:1|
rabbit|Кролик;тушёный|Rabbit;stewed|206|30.4|8.4|0|gram:1|крольчатина
venison|Оленина;запечённая|Venison;roasted|158|30.2|3.2|0|gram:1|дичь
"""

    val fish = """
salmon-raw|Лосось;сырой|Salmon;raw|208|20.4|13.4|0|gram:1|сёмга рыба красная
salmon|Лосось;запечённый|Salmon;baked|206|22.1|12.3|0|gram:1|сёмга рыба красная
pink-salmon-raw|Горбуша;сырая|Pink salmon;raw|127|20.5|4.4|0|gram:1|рыба красная
pink-salmon|Горбуша;запечённая|Pink salmon;baked|153|24.6|5.3|0|gram:1|рыба красная
salmon-smoked|Лосось;копчёный|Salmon;smoked|117|18.3|4.3|0|slice:15|сёмга рыба слабосолёная
trout-raw|Форель;сырая|Trout;raw|141|19.9|6.2|0|gram:1|рыба красная
trout|Форель;запечённая|Trout;baked|168|23.8|7.4|0|gram:1|рыба красная
cod-raw|Треска;сырая|Cod;raw|82|17.8|0.7|0|gram:1|рыба белая
cod|Треска;запечённая|Cod;baked|105|22.8|0.9|0|gram:1|рыба белая
pollock-raw|Минтай;сырой|Pollock;raw|76|17.2|0.8|0|gram:1|рыба белая
pollock|Минтай;запечённый|Pollock;baked|87|19.4|1|0|gram:1|рыба белая
haddock|Пикша;запечённая|Haddock;baked|90|20|0.6|0|gram:1|рыба белая
hake|Хек;запечённый|Hake;baked|116|23.5|1.7|0|gram:1|рыба белая
halibut|Палтус;запечённый|Halibut;baked|111|22.5|1.6|0|gram:1|рыба
flounder|Камбала;запечённая|Flounder;baked|86|15.2|2.4|0|gram:1|рыба
mackerel-raw|Скумбрия;сырая|Mackerel;raw|205|18.6|13.9|0|gram:1|рыба
mackerel|Скумбрия;запечённая|Mackerel;baked|262|23.9|17.8|0|gram:1|рыба
herring|Сельдь солёная|Salted herring|217|19.8|15.4|0|slice:15|селёдка рыба
sardines|Сардины в масле|Sardines in oil|208|24.6|11.4|0|gram:1|рыба консервы
tuna-water|Тунец в собственном соку|Tuna in water|116|25.5|0.8|0|gram:1|рыба консервы
tuna-oil|Тунец в масле|Tuna in oil|198|29.1|8.2|0|gram:1|рыба консервы
tuna-raw|Тунец;сырой|Tuna;raw|109|24.4|0.5|0|gram:1|рыба
carp|Карп;запечённый|Carp;baked|162|22.9|7.2|0|gram:1|рыба
pike|Щука;запечённая|Pike;baked|113|24.7|0.9|0|gram:1|рыба
pike-perch|Судак;запечённый|Pike perch;baked|119|24.5|1.6|0|gram:1|рыба
tilapia|Тилапия;запечённая|Tilapia;baked|128|26.1|2.6|0|gram:1|рыба
catfish|Сом;запечённый|Catfish;baked|144|18.4|7.2|0|gram:1|рыба
sea-bass|Сибас;запечённый|Sea bass;baked|124|23.6|2.6|0|gram:1|рыба
eel|Угорь;запечённый|Eel;baked|236|23.6|14.9|0|gram:1|рыба
anchovies|Анчоусы в масле|Anchovies in oil|210|28.9|9.7|0|piece:4|рыба
caviar|Икра красная|Red caviar|264|24.6|17.9|4|tsp:10|чёрная рыба
shrimp-raw|Креветки;сырые|Shrimp;raw|85|20.1|0.5|0|gram:1|морепродукты
shrimp|Креветки;варёные|Shrimp;boiled|99|24|0.3|0.2|gram:1|морепродукты
squid|Кальмар;сырой|Squid;raw|92|15.6|1.4|3.1|gram:1|морепродукты
mussels|Мидии;варёные|Mussels;boiled|172|23.8|4.5|7.4|gram:1|морепродукты
scallops|Гребешки;варёные|Scallops;boiled|111|20.5|0.8|5.4|gram:1|морепродукты
crab|Мясо краба|Crab meat|83|17.9|0.7|0|gram:1|морепродукты
"""

    val vegetables = """
potato-raw|Картофель;сырой|Potato;raw|77|2|0.1|17.5|piece:120|картошка
potato-boiled|Картофель;варёный|Potato;boiled|86|1.7|0.1|20|gram:1|картошка
potato-baked|Картофель в мундире;запечённый|Potato with skin;baked|95|2.6|0.1|21.4|piece:170|картошка
sweet-potato|Батат;варёный|Sweet potato;boiled|76|1.4|0.1|17.7|gram:1|
cucumber|Огурец|Cucumber|15|0.7|0.1|3.6|piece:120|огурцы
tomato|Помидор|Tomato|18|0.9|0.2|3.9|piece:120|помидоры томат
tomato-cherry|Помидоры черри|Cherry tomatoes|18|0.9|0.2|3.9|piece:15|томат
tomato-canned|Помидоры в собственном соку|Canned tomatoes|16|0.8|0.2|3.5|gram:1|томат
pepper-sweet|Перец сладкий|Sweet pepper|26|1|0.3|6|piece:120|болгарский
pepper-hot|Перец острый|Chili pepper|40|1.9|0.4|8.8|piece:15|чили
cabbage|Капуста белокочанная|Cabbage|25|1.3|0.1|5.8|gram:1|
cabbage-boiled|Капуста;тушёная без масла|Cabbage;stewed, no oil|23|1.3|0.1|5.5|gram:1|
sauerkraut|Капуста квашеная|Sauerkraut|19|0.9|0.1|4.3|gram:1|
cabbage-red|Капуста краснокочанная|Red cabbage|31|1.4|0.2|7.4|gram:1|
cabbage-napa|Капуста пекинская|Napa cabbage|16|1.2|0.2|3.2|gram:1|
broccoli-raw|Брокколи;сырая|Broccoli;raw|34|2.8|0.4|6.6|gram:1|капуста
broccoli|Брокколи;варёная|Broccoli;boiled|35|2.4|0.4|7.2|gram:1|капуста
cauliflower-raw|Капуста цветная;сырая|Cauliflower;raw|25|1.9|0.3|5|gram:1|
cauliflower|Капуста цветная;варёная|Cauliflower;boiled|23|1.8|0.5|4.1|gram:1|
brussels-sprouts|Капуста брюссельская;варёная|Brussels sprouts;boiled|36|2.5|0.5|7.1|gram:1|
kohlrabi|Кольраби|Kohlrabi|27|1.7|0.1|6.2|gram:1|капуста
carrot|Морковь|Carrot|41|0.9|0.2|9.6|piece:75|
carrot-boiled|Морковь;варёная|Carrot;boiled|35|0.8|0.2|8.2|gram:1|
beet|Свёкла;сырая|Beetroot;raw|43|1.6|0.2|9.6|piece:120|
beet-boiled|Свёкла;варёная|Beetroot;boiled|44|1.7|0.2|10|gram:1|
onion|Лук репчатый|Onion|40|1.1|0.1|9.3|piece:75|
onion-green|Лук зелёный|Green onion|27|1|0.5|5.7|gram:1|
leek|Лук-порей|Leek|61|1.5|0.3|14.2|gram:1|
garlic|Чеснок|Garlic|149|6.4|0.5|33.1|piece:4|
zucchini|Кабачок;сырой|Zucchini;raw|17|1.2|0.3|3.1|gram:1|цукини
zucchini-boiled|Кабачок;тушёный без масла|Zucchini;stewed, no oil|15|1.1|0.4|2.7|gram:1|цукини
eggplant-raw|Баклажан;сырой|Eggplant;raw|25|1|0.2|5.9|piece:250|
eggplant|Баклажан;тушёный без масла|Eggplant;stewed, no oil|35|0.8|0.2|8.7|gram:1|
pumpkin-raw|Тыква;сырая|Pumpkin;raw|26|1|0.1|6.5|gram:1|
pumpkin|Тыква;варёная|Pumpkin;boiled|20|0.7|0.1|4.9|gram:1|
radish|Редис|Radish|16|0.7|0.1|3.4|piece:10|
daikon|Дайкон|Daikon|18|0.6|0.1|4.1|gram:1|редька
turnip|Репа|Turnip|28|0.9|0.1|6.4|gram:1|
celery|Сельдерей стеблевой|Celery|14|0.7|0.2|3|piece:40|
celeriac|Сельдерей корневой|Celeriac|42|1.5|0.3|9.2|gram:1|
lettuce|Салат листовой|Lettuce|15|1.4|0.1|2.9|gram:1|
lettuce-romaine|Салат романо|Romaine lettuce|17|1.2|0.3|3.3|gram:1|
lettuce-iceberg|Салат айсберг|Iceberg lettuce|14|0.9|0.1|3|gram:1|
arugula|Руккола|Arugula|25|2.6|0.7|3.6|gram:1|салат
spinach|Шпинат|Spinach|23|2.9|0.4|3.6|gram:1|
parsley|Петрушка|Parsley|36|3|0.8|6.3|gram:1|зелень
dill|Укроп|Dill|43|3.5|1.1|7|gram:1|зелень
cilantro|Кинза|Cilantro|23|2.1|0.5|3.7|gram:1|зелень кориандр
sorrel|Щавель|Sorrel|22|2|0.7|3.2|gram:1|
asparagus|Спаржа;варёная|Asparagus;boiled|22|2.4|0.2|4.1|gram:1|
corn-boiled|Кукуруза;варёная|Corn;boiled|96|3.4|1.5|21|gram:1|початок
peas-green|Горошек зелёный|Green peas|81|5.4|0.4|14.4|gram:1|
peas-canned|Горошек консервированный|Canned peas|69|4.4|0.3|12.6|tbsp:20|зелёный
beans-green|Фасоль стручковая;варёная|Green beans;boiled|35|1.9|0.3|7.9|gram:1|
mushrooms|Шампиньоны;сырые|Mushrooms;raw|22|3.1|0.3|3.3|gram:1|грибы
mushrooms-cooked|Шампиньоны;тушёные без масла|Mushrooms;stewed, no oil|28|2.2|0.5|5.3|gram:1|грибы
oyster-mushrooms|Вешенки;сырые|Oyster mushrooms;raw|33|3.3|0.4|6.1|gram:1|грибы
chanterelles|Лисички;сырые|Chanterelles;raw|32|1.5|0.5|6.9|gram:1|грибы
avocado|Авокадо|Avocado|160|2|14.7|8.5|piece:150|
olives|Маслины|Black olives|116|0.8|10.9|6|piece:4|оливки
olives-green|Оливки|Green olives|145|1|15.3|3.8|piece:4|маслины
ginger|Имбирь|Ginger|80|1.8|0.8|17.8|gram:1|
"""

    val legumes = """
beans-red|Фасоль красная;варёная|Red beans;boiled|127|8.7|0.5|22.8|gram:1|
beans-canned|Фасоль консервированная|Canned beans|124|8|1.1|21.5|gram:1|красная
beans-white|Фасоль белая;варёная|White beans;boiled|139|9.7|0.3|25.1|gram:1|
lentils-dry|Чечевица;сухая|Lentils;dry|352|24.6|1.1|63.4|gram:1|
lentils|Чечевица;варёная|Lentils;boiled|116|9|0.4|20.1|gram:1|
chickpeas-dry|Нут;сухой|Chickpeas;dry|378|20.5|6|63|gram:1|
chickpeas|Нут;варёный|Chickpeas;boiled|164|8.9|2.6|27.4|gram:1|
peas-dry|Горох;сухой|Split peas;dry|364|23.1|3.9|61.6|gram:1|
peas|Горох;варёный|Split peas;boiled|118|8.3|0.4|21.1|gram:1|гороховая каша пюре
mung-beans|Маш;варёный|Mung beans;boiled|105|7|0.4|19.1|gram:1|
soybeans|Соя;варёная|Soybeans;boiled|172|18.2|9|8.4|gram:1|
tofu|Тофу|Tofu|144|17.3|8.7|2.8|gram:1|соевый сыр
tofu-soft|Тофу шёлковый|Silken tofu|62|6.9|2.7|2.4|gram:1|соевый сыр
"""

    val fruit = """
apple|Яблоко|Apple|52|0.3|0.2|13.8|piece:180|яблоки
pear|Груша|Pear|57|0.4|0.1|15.2|piece:180|груши
banana|Банан|Banana|89|1.1|0.3|22.8|piece:120|бананы
orange|Апельсин|Orange|47|0.9|0.1|11.8|piece:150|апельсины
mandarin|Мандарин|Mandarin|53|0.8|0.3|13.3|piece:75|мандарины
grapefruit|Грейпфрут|Grapefruit|42|0.8|0.1|10.7|piece:250|
lemon|Лимон|Lemon|29|1.1|0.3|9.3|slice:10|
lime|Лайм|Lime|30|0.7|0.2|10.5|piece:60|
pomelo|Помело|Pomelo|38|0.8|0|9.6|gram:1|
kiwi|Киви|Kiwi|61|1.1|0.5|14.7|piece:75|
grapes|Виноград|Grapes|69|0.7|0.2|18.1|gram:1|
peach|Персик|Peach|39|0.9|0.2|9.5|piece:150|персики
nectarine|Нектарин|Nectarine|44|1.1|0.3|10.6|piece:140|
apricot|Абрикос|Apricot|48|1.4|0.4|11.1|piece:35|абрикосы
plum|Слива|Plum|46|0.7|0.3|11.4|piece:35|сливы
cherry|Черешня|Sweet cherry|63|1.1|0.2|16|gram:1|
cherry-sour|Вишня|Sour cherry|50|1|0.3|12.2|gram:1|
strawberry|Клубника|Strawberry|32|0.7|0.3|7.7|gram:1|ягоды земляника
raspberry|Малина|Raspberry|52|1.2|0.7|11.9|gram:1|ягоды
blueberry|Черника|Blueberry|57|0.7|0.3|14.5|gram:1|голубика ягоды
blackberry|Ежевика|Blackberry|43|1.4|0.5|9.6|gram:1|ягоды
currant-black|Смородина чёрная|Blackcurrant|63|1.4|0.4|15.4|gram:1|ягоды
currant-red|Смородина красная|Redcurrant|56|1.4|0.2|13.8|gram:1|ягоды
gooseberry|Крыжовник|Gooseberry|44|0.9|0.6|10.2|gram:1|ягоды
cranberry|Клюква|Cranberry|46|0.5|0.1|12|gram:1|ягоды
watermelon|Арбуз|Watermelon|30|0.6|0.1|7.5|gram:1|
melon|Дыня|Melon|34|0.8|0.2|8.2|gram:1|
pineapple|Ананас|Pineapple|50|0.5|0.1|13.1|gram:1|
mango|Манго|Mango|60|0.8|0.4|15|piece:200|
persimmon|Хурма|Persimmon|70|0.6|0.2|18.6|piece:170|
pomegranate|Гранат|Pomegranate|83|1.7|1.2|18.7|gram:1|
papaya|Папайя|Papaya|43|0.5|0.3|10.8|gram:1|
fig|Инжир|Fig|74|0.8|0.3|19.2|piece:50|
quince|Айва|Quince|57|0.4|0.1|15.3|piece:200|
passion-fruit|Маракуйя|Passion fruit|97|2.2|0.7|23.4|piece:18|
raisins|Изюм|Raisins|299|3.3|0.2|79.3|tbsp:15|сухофрукты
dried-apricots|Курага|Dried apricots|241|3.4|0.5|62.6|piece:8|сухофрукты
prunes|Чернослив|Prunes|240|2.2|0.4|63.9|piece:10|сухофрукты
dates|Финики|Dates|282|2.5|0.4|75|piece:8|сухофрукты
dried-figs|Инжир сушёный|Dried figs|249|3.3|0.9|63.9|piece:10|сухофрукты
dried-apples|Яблоки сушёные|Dried apples|243|0.9|0.3|65.9|gram:1|сухофрукты
"""

    val nuts = """
almonds|Миндаль|Almonds|579|21.1|49.9|21.6|piece:1.2|орехи
walnuts|Грецкий орех|Walnuts|654|15.2|65.2|13.7|piece:4|орехи
hazelnuts|Фундук|Hazelnuts|628|14.9|60.8|16.7|piece:1.4|орехи
cashews|Кешью|Cashews|553|18.2|43.9|30.2|piece:1.6|орехи
pistachios|Фисташки|Pistachios|560|20.2|45.3|27.2|gram:1|орехи
peanuts|Арахис;сырой|Peanuts;raw|567|25.8|49.2|16.1|gram:1|орехи
peanuts-roasted|Арахис;жареный|Peanuts;roasted|587|24.4|49.7|21.3|gram:1|орехи
pine-nuts|Кедровый орех|Pine nuts|673|13.7|68.4|13.1|tbsp:10|орехи
pecans|Пекан|Pecans|691|9.2|72|13.9|gram:1|орехи
brazil-nuts|Бразильский орех|Brazil nuts|659|14.3|67.1|11.7|piece:5|орехи
macadamia|Макадамия|Macadamia|718|7.9|75.8|13.8|gram:1|орехи
coconut|Кокос, мякоть|Coconut meat|354|3.3|33.5|15.2|gram:1|
coconut-dried|Кокосовая стружка|Desiccated coconut|660|6.9|64.5|23.6|tbsp:6|
sunflower-seeds|Семечки подсолнечные|Sunflower seeds|584|20.8|51.5|20|gram:1|семена
pumpkin-seeds|Семечки тыквенные|Pumpkin seeds|559|30.2|49|10.7|gram:1|семена
sesame|Кунжут|Sesame seeds|573|17.7|49.7|23.4|tbsp:9|семена
flax|Семена льна|Flax seeds|534|18.3|42.2|28.9|tbsp:10|
chia|Семена чиа|Chia seeds|486|16.5|30.7|42.1|tbsp:12|
poppy|Мак|Poppy seeds|525|18|41.6|28.1|tbsp:9|семена
peanut-butter|Арахисовая паста|Peanut butter|598|22.2|51.4|22.3|tbsp:16|
almond-butter|Миндальная паста|Almond butter|614|21|55.5|18.8|tbsp:16|урбеч
tahini|Тахини|Tahini|592|17.4|53|21.5|tbsp:15|кунжутная паста
"""

    val oils = """
oil-sunflower|Масло подсолнечное|Sunflower oil|884|0|100|0|tsp:5;tbsp:14|растительное
oil-olive|Масло оливковое|Olive oil|884|0|100|0|tsp:5;tbsp:14|растительное
oil-rapeseed|Масло рапсовое|Canola oil|884|0|100|0|tsp:5;tbsp:14|растительное
oil-coconut|Масло кокосовое|Coconut oil|892|0|99.1|0|tsp:5;tbsp:14|
oil-flax|Масло льняное|Flaxseed oil|884|0.1|100|0|tsp:5;tbsp:14|растительное
"""

    val sugar = """
sugar|Сахар|Sugar|387|0|0|100|tsp:5;tbsp:15|песок
honey|Мёд|Honey|304|0.3|0|82.4|tsp:7;tbsp:21|
cocoa|Какао-порошок|Cocoa powder|228|19.6|13.7|57.9|tbsp:5|
"""

    val cooking = """
tomato-paste|Томатная паста|Tomato paste|82|4.3|0.5|18.9|tsp:5;tbsp:16|томат помидоры
tomato-dried|Помидоры вяленые|Sun-dried tomatoes|258|14.1|3|55.8|piece:2|томат сушёные
cucumber-pickled|Огурец солёный|Pickled cucumber|12|0.5|0.3|2.4|piece:65|маринованный огурцы
lemon-juice|Сок лимонный|Lemon juice|22|0.4|0.2|6.9|tsp:5;tbsp:15|лимон
vinegar|Уксус|Vinegar|18|0|0|0|tsp:5;tbsp:15|столовый
salt|Соль|Salt|0|0|0|0|tsp:6|
mustard|Горчица|Mustard|60|3.7|3.3|5.8|tsp:5|
horseradish|Хрен|Horseradish|48|1.2|0.7|11.3|tsp:5;tbsp:15|
soy-sauce|Соус соевый|Soy sauce|53|8.1|0.6|4.9|tsp:5;tbsp:16|
yeast-dry|Дрожжи сухие|Dry yeast|325|40.4|7.6|41.2|tsp:4|
yeast-fresh|Дрожжи свежие|Fresh yeast|105|8.4|1.9|18.1|gram:1|прессованные
gelatin|Желатин|Gelatin|335|85.6|0.1|0|tbsp:7|
milk-condensed|Молоко сгущённое|Condensed milk|321|7.9|8.7|54.4|tbsp:19|сгущёнка с сахаром
mayonnaise|Майонез|Mayonnaise|680|1|74.9|0.6|tbsp:14|
ketchup|Кетчуп|Ketchup|101|1|0.1|27.4|tbsp:17|томат
breadcrumbs|Сухари панировочные|Breadcrumbs|395|13.4|5.3|72|tbsp:7|панировка
broth-beef|Бульон говяжий|Beef broth|7|1.1|0.2|0|glass:240|
"""

    val drinks = """
water|Вода|Water|0|0|0|0|glass:200|
coffee|Кофе чёрный|Black coffee|1|0.1|0|0|cup:200|без сахара
tea|Чай|Tea|1|0|0|0.3|cup:200|без сахара чёрный
tea-green|Чай зелёный|Green tea|1|0.2|0|0|cup:200|без сахара
juice-orange|Сок апельсиновый|Orange juice|45|0.7|0.2|10.4|glass:200|
juice-apple|Сок яблочный|Apple juice|46|0.1|0.1|11.3|glass:200|
juice-grape|Сок виноградный|Grape juice|60|0.4|0.1|14.8|glass:200|
juice-tomato|Сок томатный|Tomato juice|17|0.8|0.3|3.5|glass:200|
"""
}
