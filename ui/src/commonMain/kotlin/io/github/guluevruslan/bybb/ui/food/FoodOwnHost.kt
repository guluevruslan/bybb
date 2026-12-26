package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.components.UnsavedChangesSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The host of the own food screens: the list "Own products and dishes", the product and
 * dish editors with their sheets, and the writes of all of them.
 */
@Composable
internal fun FoodOwnHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    products: List<OwnProduct>,
    dishes: List<Dish>,
    productsLoaded: Boolean,
    dishesLoaded: Boolean,
    addReady: Boolean,
    onMessage: (String) -> Unit,
    onInfo: (InfoTopic) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val sectionsLoaded = productsLoaded && dishesLoaded
    val editor = state.own
    val productBrands = remember(products) {
        products.mapNotNull { product ->
            product.brand?.trim()?.takeIf { it.isNotEmpty() }?.let { product.id to it }
        }.toMap()
    }

    val mineScroll = rememberScrollState()

    if (editor == null) {
        if (!sectionsLoaded) {
            Box(modifier = modifier.fillMaxSize().background(colors.background))
            return
        }
        val view = remember(
            products,
            dishes,
            language,
            state.mineQuery,
            state.mineProductsOpen,
            state.mineDishesOpen,
        ) {
            mineView(
                products = products,
                dishes = dishes,
                language = language,
                query = state.mineQuery,
                productsOpen = state.mineProductsOpen,
                dishesOpen = state.mineDishesOpen,
            )
        }
        val dishEntries = remember(language, products, sectionsLoaded) {
            if (sectionsLoaded) foodEntries(language, products, emptyList()) else emptyList()
        }
        val dishUnitsByRef = remember(dishEntries) { dishEntries.associate { it.ref to it.units } }
        FoodMineScreen(
            view = view,
            scroll = mineScroll,
            onBack = { state.back() },
            onQuery = state::changeMineQuery,
            onToggle = state::toggleMine,
            onRow = { row ->
                when (row.kind) {
                    OwnKind.PRODUCT -> products.firstOrNull { it.id == row.id }
                        ?.let { state.openOwnProductEdit(it, language) }
                    OwnKind.DISH -> dishes.firstOrNull { it.id == row.id }
                        ?.let { state.openOwnDishEdit(it, language, dishUnitsByRef) }
                }
            },
            onProduct = { name -> state.openOwnProduct(target = null, name = name) },
            onDish = { name -> state.openOwnDish(target = null, name = name) },
            modifier = modifier,
        )
        return
    }

    val ready = sectionsLoaded && (editor.target == null || addReady)
    val dishEntries = remember(language, products, sectionsLoaded) {
        if (sectionsLoaded) foodEntries(language, products, emptyList()) else emptyList()
    }
    val searchQuery = editor.searchQuery
    val searchResults = remember(searchQuery, dishEntries) {
        if (searchQuery.isNotBlank() && dishEntries.isNotEmpty()) {
            searchFood(dishEntries, searchQuery)
        } else {
            emptyList()
        }
    }
    val searchView = remember(editor, searchResults, language) {
        ownSearchView(editor = editor, results = searchResults, language = language, resultsReady = true)
    }
    val productView = if (editor.kind == OwnKind.PRODUCT) {
        val waitingDish = state.ownDish
        remember(editor, language, waitingDish) { ownProductView(editor, language, waitingDish) }
    } else {
        null
    }
    val dishView = if (editor.kind == OwnKind.DISH) {
        remember(editor, language, productBrands) { ownDishView(editor, language, productBrands) }
    } else {
        null
    }
    val recalc = editor.recalc
    val recalcViewData = if (recalc != null) {
        remember(recalc, editor, language) { recalcView(recalc, ownDisplayName(editor, language), language) }
    } else {
        null
    }

    fun saveOwn() {
        val current = state.own ?: return
        if (!ready) return
        if (current.kind == OwnKind.PRODUCT) {
            val values = ownProductValues(current)
            if (!values.canSave) return
            if (!state.beginWrite()) return
            scope.launch {
                try {
                    val product = ownProductFrom(current, values)
                    val target = current.target
                    val brandState = product.brand?.trim()?.takeIf { it.isNotEmpty() }
                    val displayName = foodDisplayName(product.name, brandState, language)
                    if (state.ownDish != null) {
                        val nutrients = requireNotNull(values.nutrients)
                        val id = current.editId ?: source.saveProduct(product).also { created ->
                            state.ownProductCreated(created, product)
                        }
                        state.finishDishProduct(id, displayName, nutrients)
                    } else if (current.editId == null) {
                        val id = source.saveProduct(product)
                        state.ownProductCreated(id, product)
                        if (target != null) {
                            source.addItem(
                                target.day,
                                target.meal,
                                FoodToLog(
                                    foodRef = id,
                                    name = product.name,
                                    state = brandState,
                                    amount = FoodLimits.DEFAULT_AMOUNT,
                                    nutrients = product.nutrients,
                                ),
                            )
                            onMessage(addedToMealText(target.meal, displayName, FoodLimits.DEFAULT_AMOUNT, language))
                            state.changeAddQuery("")
                        }
                        state.closeOwn()
                        if (target == null) state.mineCreated(OwnKind.PRODUCT)
                    } else if (target != null) {
                        if (ownDirty(current)) {
                            source.updateProduct(product, Recalculate.NOT, today)
                            state.ownProductCreated(product.id, product)
                        }
                        source.addItem(
                            target.day,
                            target.meal,
                            FoodToLog(
                                foodRef = current.editId,
                                name = product.name,
                                state = brandState,
                                amount = FoodLimits.DEFAULT_AMOUNT,
                                nutrients = product.nutrients,
                            ),
                        )
                        onMessage(addedToMealText(target.meal, displayName, FoodLimits.DEFAULT_AMOUNT, language))
                        state.changeAddQuery("")
                        state.closeOwn()
                    } else if (!ownNutrientsChanged(current, values.nutrients)) {
                        source.updateProduct(product, Recalculate.NOT, today)
                        state.closeOwn()
                    } else {
                        val counts = source.countEntries(current.editId, today)
                        if (counts.allTime <= 0) {
                            source.updateProduct(product, Recalculate.NOT, today)
                            state.closeOwn()
                        } else {
                            state.openRecalc(counts)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    onMessage(saveFailed)
                } finally {
                    state.endWrite()
                }
            }
        } else {
            val values = ownDishValues(current)
            if (!values.canSave) return
            if (!state.beginWrite()) return
            scope.launch {
                try {
                    val dish = ownDishFrom(current, values)
                    val start = dishStartLog(dish)
                    val target = current.target
                    if (current.editId == null) {
                        val id = source.saveDish(dish)
                        state.ownDishCreated(id, dish)
                        if (target != null) {
                            val nutrients = requireNotNull(values.nutrients)
                            source.addItem(
                                target.day,
                                target.meal,
                                FoodToLog(
                                    foodRef = id,
                                    name = dish.name,
                                    state = null,
                                    amount = start.amount,
                                    nutrients = nutrients,
                                    unit = start.unit,
                                    unitAmount = start.unitAmount,
                                    unitWeighted = start.unitWeighted,
                                ),
                            )
                            onMessage(
                                addedToMealText(
                                    target.meal,
                                    dish.name,
                                    start.amount,
                                    language,
                                    start.unit,
                                    start.units,
                                    start.unitAmount,
                                    start.unitWeighted,
                                ),
                            )
                            state.changeAddQuery("")
                        }
                        state.closeOwn()
                        if (target == null) state.mineCreated(OwnKind.DISH)
                    } else if (target != null) {
                        if (ownDirty(current)) {
                            source.updateDish(dish, Recalculate.NOT, today)
                            state.ownDishCreated(dish.id, dish)
                        }
                        val nutrients = requireNotNull(values.nutrients)
                        source.addItem(
                            target.day,
                            target.meal,
                            FoodToLog(
                                foodRef = current.editId,
                                name = dish.name,
                                state = null,
                                amount = start.amount,
                                nutrients = nutrients,
                                unit = start.unit,
                                unitAmount = start.unitAmount,
                                unitWeighted = start.unitWeighted,
                            ),
                        )
                        onMessage(
                            addedToMealText(
                                target.meal,
                                dish.name,
                                start.amount,
                                language,
                                start.unit,
                                start.units,
                                start.unitAmount,
                                start.unitWeighted,
                            ),
                        )
                        state.changeAddQuery("")
                        state.closeOwn()
                    } else if (!ownNutrientsChanged(current, values.nutrients)) {
                        source.updateDish(dish, Recalculate.NOT, today)
                        state.closeOwn()
                    } else {
                        val counts = source.countEntries(current.editId, today)
                        if (counts.allTime <= 0) {
                            source.updateDish(dish, Recalculate.NOT, today)
                            state.closeOwn()
                        } else {
                            state.openRecalc(counts)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    onMessage(saveFailed)
                } finally {
                    state.endWrite()
                }
            }
        }
    }

    fun confirmRecalc() {
        val current = state.own ?: return
        val sheet = current.recalc ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                if (current.kind == OwnKind.PRODUCT) {
                    val values = ownProductValues(current)
                    if (values.canSave) {
                        source.updateProduct(ownProductFrom(current, values), sheet.choice, today)
                        state.closeRecalc()
                        state.closeOwn()
                    }
                } else {
                    val values = ownDishValues(current)
                    if (values.canSave) {
                        source.updateDish(ownDishFrom(current, values), sheet.choice, today)
                        state.closeRecalc()
                        state.closeOwn()
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun confirmDelete() {
        val current = state.own ?: return
        val id = current.editId ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                when (current.kind) {
                    OwnKind.PRODUCT -> source.archiveProduct(id)
                    OwnKind.DISH -> source.archiveDish(id)
                }
                state.cancelOwnDelete()
                state.closeOwn()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    val covered = editor.searchOpen || editor.deleteAsk || recalc != null || editor.unsavedAsk
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = if (covered) {
                Modifier.fillMaxSize().clearAndSetSemantics {}
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            if (productView != null) {
                FoodProductScreen(
                    view = productView,
                    onBack = { state.back() },
                    onName = state::changeOwnName,
                    onBrand = state::changeOwnBrand,
                    onKcal = state::changeOwnKcal,
                    onKcalStep = { direction -> state.stepOwnKcal(direction, language) },
                    onProtein = state::changeOwnProtein,
                    onProteinStep = { direction -> state.stepOwnProtein(direction, language) },
                    onFat = state::changeOwnFat,
                    onFatStep = { direction -> state.stepOwnFat(direction, language) },
                    onCarbs = state::changeOwnCarbs,
                    onCarbsStep = { direction -> state.stepOwnCarbs(direction, language) },
                    onSide = { calories ->
                        if (calories) state.showOwnCalories() else state.showOwnMacros()
                    },
                    onDelete = state::askOwnDelete,
                    onSave = ::saveOwn,
                )
            } else if (dishView != null) {
                FoodDishScreen(
                    view = dishView,
                    onBack = { state.back() },
                    onName = state::changeOwnName,
                    onPartAmount = state::changeOwnPartAmount,
                    onPartStep = { index, direction -> state.stepOwnPartAmount(index, direction, language) },
                    onPartUnit = { index, kind -> state.selectOwnPartUnit(index, kind, language) },
                    onPartFocused = state::clearOwnPartFocus,
                    onPartRemove = state::removeOwnPart,
                    onAddProduct = state::showOwnPartSearch,
                    onWeight = state::changeOwnWeight,
                    onWeightStep = { direction -> state.stepOwnWeight(direction, language) },
                    onServings = state::changeOwnServings,
                    onServingsStep = state::stepOwnServings,
                    onInfo = onInfo,
                    onDelete = state::askOwnDelete,
                    onSave = ::saveOwn,
                )
            }
        }
        if (editor.searchOpen) {
            OwnPartSearchSheet(
                view = searchView,
                query = editor.searchQuery,
                onQuery = state::changeOwnPartQuery,
                onPick = { row ->
                    val entry = searchResults.firstOrNull { it.ref == row.ref }
                    if (entry != null) {
                        state.addOwnPart(entry.ref, row.title, entry.nutrients, entry.units, language)
                    }
                },
                onClose = state::closeOwnPartSearch,
                onAddOwnProduct = { state.openOwnProductFromDish() },
            )
        }
        if (editor.deleteAsk) {
            val confirm = stringResource(Res.string.delete_confirm)
            MenuSheet(
                title = "",
                actions = emptyList(),
                danger = "",
                question = ownDeleteQuestion(editor.kind, language),
                note = ownDeleteNote(language),
                confirm = confirm,
                asking = true,
                onAsk = {},
                onConfirm = ::confirmDelete,
                onClose = state::cancelOwnDelete,
            )
        }
        if (recalc != null && recalcViewData != null) {
            RecalcSheetView(
                view = recalcViewData,
                onSelect = state::selectRecalc,
                onConfirm = ::confirmRecalc,
                onClose = state::closeRecalc,
            )
        }
        if (editor.unsavedAsk) {
            UnsavedChangesSheet(
                subtitle = ownUnsavedSubtitle(editor, language),
                onSave = {
                    state.closeOwnUnsaved()
                    saveOwn()
                },
                onDiscard = {
                    state.closeOwnUnsaved()
                    state.closeOwn()
                },
                onStay = state::closeOwnUnsaved,
                blocked = ownSaveBlocker(editor, language),
            )
        }
    }
}
