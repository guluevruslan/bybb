package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodProduct
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodOwnScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val usualNorm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val curd = OwnProduct(
        id = "own:1",
        name = "Творог домашний",
        nutrients = Nutrients(1490, 140, 90, 30),
    )

    private val kefir = OwnProduct(
        id = "own:2",
        name = "Кефир",
        nutrients = Nutrients(510),
    )

    private val englishCurd = OwnProduct(
        id = "own:1",
        name = "Homemade curd",
        nutrients = Nutrients(1490, 140, 90, 30),
    )

    private fun dishPart(product: FoodProduct, name: String, grams: Int): DishPart = DishPart(
        foodRef = product.key,
        name = name,
        amount = grams * 10,
        nutrients = product.nutrients,
    )

    private fun plovDish(): Dish {
        val chicken = assertNotNull(FoodBase.find("chicken-breast-raw"))
        val rice = assertNotNull(FoodBase.find("rice-dry"))
        val carrot = assertNotNull(FoodBase.find("carrot"))
        val oil = assertNotNull(FoodBase.find("oil-sunflower"))
        return Dish(
            id = "dish:1",
            name = "Плов с курицей",
            totalWeight = 1500 * 10,
            parts = listOf(
                dishPart(chicken, "Куриная грудка, сырая", 500),
                dishPart(rice, "Рис, сухой", 300),
                dishPart(carrot, "Морковь", 200),
                dishPart(oil, "Масло подсолнечное", 50),
            ),
        )
    }

    private fun FoodState.addPart(product: FoodProduct, language: String, grams: String) {
        own.showPartSearch()
        own.addPart(
            ref = product.key,
            title = foodDisplayName(product.nameRu, product.stateRu, language),
            nutrients = product.nutrients,
            units = product.units,
            language = language,
        )
        val index = assertNotNull(own.editor).parts.lastIndex
        own.selectPartUnit(index, FoodUnitKind.GRAM, language)
        own.changePartAmount(index, grams)
    }

    @Composable
    private fun OwnContent(
        state: FoodState,
        products: List<OwnProduct> = emptyList(),
        dishes: List<Dish> = emptyList(),
        language: String = "ru",
        hasNorm: Boolean = true,
    ) {
        val plain = if (language == "ru") {
            listOf("Завтрак", "Обед", "Ужин", "Перекус")
        } else {
            listOf("Breakfast", "Lunch", "Dinner", "Snack")
        }
        val norm = if (hasNorm) usualNorm.copy(name = if (language == "ru") "Обычная" else "Norm") else null
        val source = remember(products, dishes, language, hasNorm) {
            FoodSource(
                mode = flowOf(if (hasNorm) FoodMode.NORM else FoodMode.PLAIN),
                plainMeals = flowOf(plain),
                norms = flowOf(listOfNotNull(norm)),
                mealLists = flowOf(if (hasNorm) listOf(MealList("ml1", "Main", plain)) else emptyList()),
                products = flowOf(products),
                dishes = flowOf(dishes),
                day = { date -> flowOf(FoodDay(date, emptyList(), null, null, emptyList(), null)) },
                previousDay = { null },
            )
        }
        FoodHost(
            state = state,
            source = source,
            actions = NoFoodActions,
            language = language,
            today = today,
            onMessage = {},
            onCalendar = {},
        )
    }

    @Test
    fun foodProduct() = screenshots(
        name = "food-product",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val state = remember {
            FoodState().apply {
                own.openProductEdit(curd, "ru")
                own.changeProtein("17")
            }
        }
        OwnContent(state = state, products = listOf(curd))
    }

    @Test
    fun foodProductBrand() = screenshots(
        name = "food-product-brand",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val branded = OwnProduct(
            id = "own:3",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = remember {
            FoodState().apply { own.openProductEdit(branded, "ru") }
        }
        OwnContent(state = state, products = listOf(branded))
    }

    @Test
    fun foodProductLongName() = screenshots(
        name = "food-product-long-name",
        screens = listOf(TestScreen.NARROW),
    ) {
        val longProduct = OwnProduct(
            id = "own:4",
            name = "Сверхдлинное название продукта, которое переносится в строку",
            nutrients = Nutrients(1145, 10, 1, 274),
        )
        val state = remember {
            FoodState().apply { own.openProductEdit(longProduct, "ru") }
        }
        OwnContent(state = state, products = listOf(longProduct))
    }

    @Test
    fun foodProductPlain() = screenshots(
        name = "food-product-plain",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val state = remember {
            FoodState().apply { own.openProductEdit(kefir, "ru") }
        }
        OwnContent(state = state, products = listOf(kefir))
    }

    @Test
    fun foodProductEn() = screenshots(
        name = "food-product-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val state = remember {
            FoodState().apply {
                own.openProductEdit(englishCurd, "en")
                own.changeProtein("17")
            }
        }
        OwnContent(state = state, products = listOf(englishCurd), language = "en")
    }

    @Test
    fun foodDish() = screenshots(
        name = "food-dish",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW),
    ) {
        val state = remember {
            val chicken = assertNotNull(FoodBase.find("chicken-breast-raw"))
            val rice = assertNotNull(FoodBase.find("rice-dry"))
            val carrot = assertNotNull(FoodBase.find("carrot"))
            val oil = assertNotNull(FoodBase.find("oil-sunflower"))
            FoodState().apply {
                openAdd(today, "Завтрак")
                openOwnDish(addTarget, "Плов с курицей")
                addPart(chicken, "ru", "500")
                addPart(rice, "ru", "300")
                addPart(carrot, "ru", "200")
                addPart(oil, "ru", "50")
                own.changeWeight("1500")
            }
        }
        OwnContent(state = state)
    }

    @Test
    fun foodDishBrand() = screenshots(
        name = "food-dish-brand",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val branded = OwnProduct(
            id = "own:3",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = remember {
            FoodState().apply {
                openAdd(today, "Завтрак")
                openOwnDish(addTarget, "Соус")
                own.showPartSearch()
                own.addPart(
                    ref = "own:3",
                    title = "Кетчуп Heinz",
                    nutrients = Nutrients(1145, 10, 1, 274),
                    units = emptyList(),
                    language = "ru",
                )
                own.changePartAmount(0, "100")
                own.showPartSearch()
                own.addPart(
                    ref = "ketchup",
                    title = "Кетчуп",
                    nutrients = Nutrients(1010, 10, 1, 274),
                    units = emptyList(),
                    language = "ru",
                )
                own.changePartAmount(1, "50")
            }
        }
        OwnContent(state = state, products = listOf(branded))
    }

    @Test
    fun foodDishUnits() = screenshots(
        name = "food-dish-units",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val state = remember {
            val beef = assertNotNull(FoodBase.find("beef-lean-raw"))
            val egg = assertNotNull(FoodBase.find("egg-boiled"))
            FoodState().apply {
                openAdd(today, "Завтрак")
                openOwnDish(addTarget, "Салат")
                own.showPartSearch()
                own.addPart(
                    ref = beef.key,
                    title = foodDisplayName(beef.nameRu, beef.stateRu, "ru"),
                    nutrients = beef.nutrients,
                    units = beef.units,
                    language = "ru",
                )
                own.showPartSearch()
                own.addPart(
                    ref = egg.key,
                    title = foodDisplayName(egg.nameRu, egg.stateRu, "ru"),
                    nutrients = egg.nutrients,
                    units = egg.units,
                    language = "ru",
                )
            }
        }
        OwnContent(state = state)
    }

    @Test
    fun foodDishLongUnitSuffix() = screenshots(
        name = "food-dish-long-suffix",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val state = remember {
            val paste = assertNotNull(FoodBase.find("tomato-paste"))
            FoodState().apply {
                openAdd(today, "Завтрак")
                openOwnDish(addTarget, "Соус")
                own.showPartSearch()
                own.addPart(
                    ref = paste.key,
                    title = foodDisplayName(paste.nameRu, paste.stateRu, "ru"),
                    nutrients = paste.nutrients,
                    units = paste.units,
                    language = "ru",
                )
                own.selectPartUnit(0, FoodUnitKind.TABLESPOON, "ru")
                own.changePartAmount(0, "0,25")
            }
        }
        OwnContent(state = state)
    }

    @Test
    fun foodRecalc() = screenshots(
        name = "food-recalc",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState().apply {
                own.openProductEdit(curd, "ru")
                own.changeProtein("17")
                own.openRecalc(EntryCounts(sevenDays = 3, thirtyDays = 11, allTime = 26))
            }
        }
        OwnContent(state = state, products = listOf(curd))
    }

    @Test
    fun foodDishSearchNothingFound() = screenshots(
        name = "food-dish-search-nothing-found",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val state = remember {
            FoodState().apply {
                openOwnDish(null, "Борщ")
                own.showPartSearch()
                own.changePartQuery("кимчи")
            }
        }
        OwnContent(state = state)
    }

    @Test
    fun foodMine() = screenshots(
        name = "food-mine",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply { openMine() }
        }
        OwnContent(state = state, products = listOf(curd), dishes = listOf(plovDish()))
    }

    @Test
    fun foodMineBrand() = screenshots(
        name = "food-mine-brand",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val branded = OwnProduct(
            id = "own:3",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply { openMine() }
        }
        OwnContent(state = state, products = listOf(curd, branded), dishes = listOf(plovDish()))
    }

    @Test
    fun foodMineOpened() = screenshots(
        name = "food-mine-opened",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val branded = OwnProduct(
            id = "own:3",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply {
                openMine()
                toggleMine(OwnKind.PRODUCT)
                toggleMine(OwnKind.DISH)
            }
        }
        OwnContent(state = state, products = listOf(curd, branded), dishes = listOf(plovDish()))
    }

    @Test
    fun foodMineSearch() = screenshots(
        name = "food-mine-search",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val branded = OwnProduct(
            id = "own:3",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply {
                openMine()
                changeMineQuery("к")
            }
        }
        OwnContent(state = state, products = listOf(curd, branded), dishes = listOf(plovDish()))
    }

    @Test
    fun foodMineNothingFound() = screenshots(
        name = "food-mine-nothing-found",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply {
                openMine()
                changeMineQuery("кекс")
            }
        }
        OwnContent(state = state, products = listOf(curd), dishes = listOf(plovDish()))
    }

    @Test
    fun foodMineEmpty() = screenshots(
        name = "food-mine-empty",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply { openMine() }
        }
        OwnContent(state = state)
    }

    @Test
    fun foodUnsaved() = screenshots(
        name = "food-unsaved",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState().apply {
                own.openProductEdit(curd, "ru")
                own.changeProtein("17")
                own.openUnsaved()
            }
        }
        OwnContent(state = state, products = listOf(curd))
    }
}
