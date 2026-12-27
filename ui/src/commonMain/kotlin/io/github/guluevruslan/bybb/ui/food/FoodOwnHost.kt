package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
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
    val editor = state.own.editor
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
                        ?.let { state.own.openProductEdit(it, language) }
                    OwnKind.DISH -> dishes.firstOrNull { it.id == row.id }
                        ?.let { state.own.openDishEdit(it, language, dishUnitsByRef) }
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
        val waitingDish = state.own.waitingDish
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
        val current = state.own.editor ?: return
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
                    if (state.own.waitingDish != null) {
                        val nutrients = requireNotNull(values.nutrients)
                        val id = current.editId ?: source.saveProduct(product).also { created ->
                            state.own.productCreated(created, product)
                        }
                        state.own.finishDishProduct(id, displayName, nutrients)
                    } else if (current.editId == null) {
                        val id = source.saveProduct(product)
                        state.own.productCreated(id, product)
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
                        state.own.close()
                        if (target == null) state.mineCreated(OwnKind.PRODUCT)
                    } else if (target != null) {
                        if (ownDirty(current)) {
                            source.updateProduct(product, Recalculate.NOT, today)
                            state.own.productCreated(product.id, product)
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
                        state.own.close()
                    } else if (!ownNutrientsChanged(current, values.nutrients)) {
                        source.updateProduct(product, Recalculate.NOT, today)
                        state.own.close()
                    } else {
                        val counts = source.countEntries(current.editId, today)
                        if (counts.allTime <= 0) {
                            source.updateProduct(product, Recalculate.NOT, today)
                            state.own.close()
                        } else {
                            state.own.openRecalc(counts)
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
                        state.own.dishCreated(id, dish)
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
                        state.own.close()
                        if (target == null) state.mineCreated(OwnKind.DISH)
                    } else if (target != null) {
                        if (ownDirty(current)) {
                            source.updateDish(dish, Recalculate.NOT, today)
                            state.own.dishCreated(dish.id, dish)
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
                        state.own.close()
                    } else if (!ownNutrientsChanged(current, values.nutrients)) {
                        source.updateDish(dish, Recalculate.NOT, today)
                        state.own.close()
                    } else {
                        val counts = source.countEntries(current.editId, today)
                        if (counts.allTime <= 0) {
                            source.updateDish(dish, Recalculate.NOT, today)
                            state.own.close()
                        } else {
                            state.own.openRecalc(counts)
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
        val current = state.own.editor ?: return
        val sheet = current.recalc ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                if (current.kind == OwnKind.PRODUCT) {
                    val values = ownProductValues(current)
                    if (values.canSave) {
                        source.updateProduct(ownProductFrom(current, values), sheet.choice, today)
                        state.own.closeRecalc()
                        state.own.close()
                    }
                } else {
                    val values = ownDishValues(current)
                    if (values.canSave) {
                        source.updateDish(ownDishFrom(current, values), sheet.choice, today)
                        state.own.closeRecalc()
                        state.own.close()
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
        val current = state.own.editor ?: return
        val id = current.editId ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                when (current.kind) {
                    OwnKind.PRODUCT -> source.archiveProduct(id)
                    OwnKind.DISH -> source.archiveDish(id)
                }
                state.own.cancelDelete()
                state.own.close()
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
            modifier = Modifier.fillMaxSize().hiddenWhen(covered),
        ) {
            if (productView != null) {
                FoodProductScreen(
                    view = productView,
                    onBack = { state.back() },
                    onName = state.own::changeName,
                    onBrand = state.own::changeBrand,
                    onKcal = state.own::changeKcal,
                    onKcalStep = { direction -> state.own.stepKcal(direction, language) },
                    onProtein = state.own::changeProtein,
                    onProteinStep = { direction -> state.own.stepProtein(direction, language) },
                    onFat = state.own::changeFat,
                    onFatStep = { direction -> state.own.stepFat(direction, language) },
                    onCarbs = state.own::changeCarbs,
                    onCarbsStep = { direction -> state.own.stepCarbs(direction, language) },
                    onSide = { calories ->
                        if (calories) state.own.showCalories() else state.own.showMacros()
                    },
                    onDelete = state.own::askDelete,
                    onSave = ::saveOwn,
                )
            } else if (dishView != null) {
                FoodDishScreen(
                    view = dishView,
                    onBack = { state.back() },
                    onName = state.own::changeName,
                    onPartAmount = state.own::changePartAmount,
                    onPartStep = { index, direction -> state.own.stepPartAmount(index, direction, language) },
                    onPartUnit = { index, kind -> state.own.selectPartUnit(index, kind, language) },
                    onPartFocused = state.own::clearPartFocus,
                    onPartRemove = state.own::removePart,
                    onAddProduct = state.own::showPartSearch,
                    onWeight = state.own::changeWeight,
                    onWeightStep = { direction -> state.own.stepWeight(direction, language) },
                    onServings = state.own::changeServings,
                    onServingsStep = state.own::stepServings,
                    onInfo = onInfo,
                    onDelete = state.own::askDelete,
                    onSave = ::saveOwn,
                )
            }
        }
        if (editor.searchOpen) {
            OwnPartSearchSheet(
                view = searchView,
                query = editor.searchQuery,
                onQuery = state.own::changePartQuery,
                onPick = { row ->
                    val entry = searchResults.firstOrNull { it.ref == row.ref }
                    if (entry != null) {
                        state.own.addPart(entry.ref, row.title, entry.nutrients, entry.units, language)
                    }
                },
                onClose = state.own::closePartSearch,
                onAddOwnProduct = { state.own.openProductFromDish() },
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
                onClose = state.own::cancelDelete,
            )
        }
        if (recalc != null && recalcViewData != null) {
            RecalcSheetView(
                view = recalcViewData,
                onSelect = state.own::selectRecalc,
                onConfirm = ::confirmRecalc,
                onClose = state.own::closeRecalc,
            )
        }
        if (editor.unsavedAsk) {
            UnsavedChangesSheet(
                subtitle = ownUnsavedSubtitle(editor, language),
                onSave = {
                    state.own.closeUnsaved()
                    saveOwn()
                },
                onDiscard = {
                    state.own.closeUnsaved()
                    state.own.close()
                },
                onStay = state.own::closeUnsaved,
                blocked = ownSaveBlocker(editor, language),
            )
        }
    }
}
