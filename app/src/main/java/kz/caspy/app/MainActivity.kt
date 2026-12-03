package kz.caspy.app

import android.content.Context
import android.util.Base64
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val INITIAL_BALANCE = 125000L
private const val TEST_CODE = "1234"
private val Red = Color(0xFFE30613)
private val PageBackground = Color(0xFFF5F5F7)
private val DarkText = Color(0xFF222222)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { CaspyApp(applicationContext) } }
    }
}

private data class Transaction(val title: String, val detail: String, val amount: Long)
private data class ShopProduct(
    val id: Int,
    val name: String,
    val description: String,
    val details: String,
    val price: Long,
    val imageUrl: String
)
private data class CartItem(val product: ShopProduct, val quantity: Int)
private data class ShopOrder(val number: Int, val items: List<CartItem>, val total: Long, val deliveryInfo: String, val status: Int)
private data class ProductReview(val author: String, val rating: Int, val text: String)

private val shopProducts = listOf(
    ShopProduct(1, "Смартфон", "Современный смартфон", "Демонстрационная модель смартфона с ярким экраном, качественной камерой и достаточной памятью для повседневных задач. Перед покупкой проверьте характеристики конкретной модели.", 149990L, "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=800&q=80"),
    ShopProduct(2, "Наушники", "Беспроводные наушники", "Беспроводные наушники для музыки, звонков и видео. Компактный корпус, удобное использование в дороге и дома. Характеристики указаны для демонстрационного каталога.", 24990L, "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80"),
    ShopProduct(3, "Умные часы", "Часы для повседневного использования", "Умные часы для просмотра уведомлений и отслеживания повседневной активности. Подойдут для демонстрации карточки товара, рейтинга и отзывов.", 39990L, "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80"),
    ShopProduct(4, "Портативная колонка", "Компактная Bluetooth-колонка", "Портативная колонка для прослушивания музыки дома или на прогулке. Указанные характеристики и цена являются демонстрационными.", 19990L, "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=800&q=80")
)

@Composable
fun CaspyApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("caspy_preferences", Context.MODE_PRIVATE) }
    var isRegistered by remember { mutableStateOf(prefs.getBoolean("registered", false)) }
    var userName by remember { mutableStateOf(prefs.getString("user_name", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("phone", "") ?: "") }

    // Баланс сохраняется между запусками приложения на этом устройстве.
    var balance by remember { mutableLongStateOf(prefs.getLong("balance", INITIAL_BALANCE)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePage by remember { mutableStateOf("home") }
    var notice by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var selectedPaymentService by remember { mutableStateOf("Мобильная связь") }
    var cart by remember { mutableStateOf(listOf<CartItem>()) }
    var nextOrderNumber by remember { mutableIntStateOf(prefs.getInt("next_order_number", 1)) }
    val shopOrders = remember {
        mutableStateListOf<ShopOrder>().apply {
            val saved = prefs.getString("shop_orders", "") ?: ""
            saved.lines().filter { it.isNotBlank() }.forEach { line ->
                val parts = line.split(";", limit = 5)
                if (parts.size == 5) {
                    val number = parts[0].toIntOrNull()
                    val total = parts[1].toLongOrNull()
                    val status = parts[3].toIntOrNull()
                    val deliveryInfo = try { String(Base64.decode(parts[2], Base64.DEFAULT), Charsets.UTF_8) } catch (_: Exception) { "" }
                    val items = parts[4].split(",").mapNotNull { entry ->
                        val pair = entry.split(":")
                        val productId = pair.getOrNull(0)?.toIntOrNull()
                        val quantity = pair.getOrNull(1)?.toIntOrNull()
                        val product = shopProducts.find { it.id == productId }
                        if (product != null && quantity != null && quantity > 0) CartItem(product, quantity) else null
                    }
                    if (number != null && total != null && status != null && items.isNotEmpty()) {
                        add(ShopOrder(number, items, total, deliveryInfo, status.coerceIn(0, 3)))
                    }
                }
            }
        }
    }
    var selectedOrderNumber by remember { mutableIntStateOf(-1) }

    fun encodeField(value: String): String = Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun persistShopOrders() {
        val serialized = shopOrders.joinToString("\\n") { order ->
            val items = order.items.joinToString(",") { "${it.product.id}:${it.quantity}" }
            "${order.number};${order.total};${encodeField(order.deliveryInfo)};${order.status};$items"
        }
        prefs.edit().putString("shop_orders", serialized).apply()
    }

    fun decodeField(value: String): String = try {
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
    } catch (_: Exception) { "" }
    val transactions = remember {
        mutableStateListOf<Transaction>().apply {
            val saved = prefs.getString("transactions", null)
            if (!saved.isNullOrBlank()) {
                saved.lines().forEach { line ->
                    val parts = line.split(";", limit = 3)
                    if (parts.size == 3) {
                        val amount = parts[2].toLongOrNull()
                        if (amount != null) add(Transaction(decodeField(parts[0]), decodeField(parts[1]), amount))
                    }
                }
            }
            if (isEmpty()) add(Transaction("Начальный баланс", "Демонстрационный счёт", balance))
        }
    }

    // Сохраняем отзывы и список купленных товаров на устройстве.
    val reviewsByProduct = remember {
        mutableStateMapOf<Int, List<ProductReview>>().apply {
            shopProducts.forEach { product ->
                val saved = prefs.getString("reviews_${product.id}", "") ?: ""
                val parsed = saved.split("\n").filter { it.contains("|") }.mapNotNull { line ->
                    val parts = line.split("|", limit = 3)
                    if (parts.size == 3) {
                        val rating = parts[1].toIntOrNull()
                        if (rating != null) ProductReview(parts[0], rating, parts[2]) else null
                    } else null
                }
                this[product.id] = parsed
            }
        }
    }
    val purchasedProductIds = remember {
        mutableStateListOf<Int>().apply {
            val saved = prefs.getString("purchased_product_ids", "") ?: ""
            addAll(saved.split(",").mapNotNull { it.toIntOrNull() })
        }
    }

    fun updateBalance(newBalance: Long) {
        balance = newBalance
        prefs.edit().putLong("balance", newBalance).apply()
    }
    fun persistTransactions() {
        val serialized = transactions.joinToString("\n") {
            "${encodeField(it.title)};${encodeField(it.detail)};${it.amount}"
        }
        prefs.edit().putString("transactions", serialized).apply()
    }
    fun addTransaction(title: String, detail: String, amount: Long) {
        transactions.add(0, Transaction(title, detail, amount))
        persistTransactions()
    }
    fun persistPurchasedIds() {
        prefs.edit().putString("purchased_product_ids", purchasedProductIds.distinct().joinToString(",")).apply()
    }
    fun logout() {
        prefs.edit().putBoolean("registered", false).apply()
        isRegistered = false
        selectedTab = 0
        activePage = "home"
        notice = ""
    }

    if (!isRegistered) {
        RegistrationScreen(phone) { newName, newPhone ->
            userName = newName
            phone = newPhone
            isRegistered = true
            prefs.edit().putBoolean("registered", true)
                .putString("user_name", newName)
                .putString("phone", newPhone).apply()
        }
        return
    }

    Scaffold(
        containerColor = PageBackground,
        bottomBar = {
            if (activePage == "home" || activePage == "history") {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(selectedTab == 0, { selectedTab = 0; activePage = "home"; notice = "" }, { Icon(Icons.Default.Home, null) }, label = { Text("Главная") })
                    NavigationBarItem(selectedTab == 1, { selectedTab = 1; activePage = "home"; notice = "" }, { Icon(Icons.Default.AccountBalanceWallet, null) }, label = { Text("Мой банк") })
                    NavigationBarItem(selectedTab == 2, { selectedTab = 2; activePage = "home"; notice = "" }, { Icon(Icons.Default.GridView, null) }, label = { Text("Платежи") })
                    NavigationBarItem(selectedTab == 3, { selectedTab = 3; activePage = "home"; notice = "" }, { Icon(Icons.Default.ShoppingBag, null) }, label = { Text("Магазин") })
                    NavigationBarItem(selectedTab == 4, { selectedTab = 4; activePage = "home"; notice = "" }, { Icon(Icons.Default.Person, null) }, label = { Text("Профиль") })
                }
            }
        }
    ) { padding ->
        when (activePage) {
            "topup" -> TopUpScreen(
                Modifier.padding(padding), balance, formError,
                onBack = { activePage = "home"; formError = "" },
                onTopUp = { amount ->
                    when {
                        amount <= 0L -> formError = "Введите сумму больше нуля"
                        amount > 100_000_000L -> formError = "Сумма пополнения слишком большая"
                        balance > Long.MAX_VALUE - amount -> formError = "Сумма превышает допустимый баланс"
                        else -> {
                            updateBalance(balance + amount)
                            addTransaction("Пополнение баланса", "Демо-пополнение", amount)
                            formError = ""
                            notice = "Баланс пополнен на ${amount.formatMoney()} ₸"
                            activePage = "home"
                            selectedTab = 0
                        }
                    }
                }
            )
            "transfer" -> TransferScreen(Modifier.padding(padding), balance, formError, { activePage = "home"; formError = "" }) { recipient, amount ->
                when {
                    recipient.isBlank() -> formError = "Укажите получателя"
                    amount <= 0L -> formError = "Введите сумму больше нуля"
                    amount > balance -> formError = "Недостаточно средств"
                    else -> {
                        updateBalance(balance - amount)
                        addTransaction("Перевод", "Получатель: $recipient", -amount)
                        notice = "Перевод выполнен в деморежиме"
                        formError = ""
                        activePage = "home"
                    }
                }
            }
            "payment" -> PaymentScreen(Modifier.padding(padding), balance, selectedPaymentService, formError, { activePage = "home"; formError = "" }) { service, amount ->
                when {
                    amount <= 0L -> formError = "Введите сумму больше нуля"
                    amount > balance -> formError = "Недостаточно средств"
                    else -> {
                        updateBalance(balance - amount)
                        addTransaction("Платёж", service, -amount)
                        notice = "Платёж выполнен в деморежиме"
                        formError = ""
                        activePage = "home"
                    }
                }
            }
            "history" -> HistoryScreen(Modifier.padding(padding), transactions.toList())
            "orders" -> OrdersScreen(
                Modifier.padding(padding),
                shopOrders.toList(),
                selectedOrderNumber,
                onBack = { activePage = "home"; selectedTab = 3 },
                onOpenOrder = { selectedOrderNumber = it; activePage = "order_tracking" }
            )
            "order_tracking" -> shopOrders.find { it.number == selectedOrderNumber }?.let { order ->
                OrderTrackingScreen(
                    Modifier.padding(padding),
                    order,
                    onBack = { activePage = "orders" },
                    onAdvanceStatus = {
                        val index = shopOrders.indexOfFirst { it.number == order.number }
                        if (index >= 0 && shopOrders[index].status < 3) {
                            shopOrders[index] = shopOrders[index].copy(status = shopOrders[index].status + 1)
                            persistShopOrders()
                        }
                    }
                )
            } ?: OrdersScreen(Modifier.padding(padding), shopOrders.toList(), selectedOrderNumber,
                onBack = { activePage = "home"; selectedTab = 3 },
                onOpenOrder = { selectedOrderNumber = it; activePage = "order_tracking" })
            "product" -> selectedProduct?.let { product ->
                ProductDetailScreen(
                    modifier = Modifier.padding(padding),
                    product = product,
                    reviews = reviewsByProduct[product.id] ?: emptyList(),
                    canReview = product.id in purchasedProductIds,
                    onBack = { activePage = "home"; selectedTab = 3 },
                    onAddToCart = {
                        val existing = cart.find { it.product.id == product.id }
                        cart = if (existing == null) cart + CartItem(product, 1)
                        else cart.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
                        activePage = "cart"
                    },
                    onSubmitReview = { rating, text ->
                        val newReview = ProductReview(userName.ifBlank { "Пользователь" }, rating, text.trim().replace("|", "/").replace("\n", " "))
                        val updated = (reviewsByProduct[product.id] ?: emptyList()) + newReview
                        reviewsByProduct[product.id] = updated
                        val serialized = updated.joinToString("\n") { "${it.author}|${it.rating}|${it.text}" }
                        prefs.edit().putString("reviews_${product.id}", serialized).apply()
                        notice = "Спасибо за отзыв!"
                    }
                )
            }
            "cart" -> CartScreen(
                Modifier.padding(padding), cart, balance,
                onBack = { activePage = "home"; selectedTab = 3 },
                onChangeQuantity = { product, quantity ->
                    cart = if (quantity <= 0) cart.filterNot { it.product.id == product.id }
                    else cart.map { if (it.product.id == product.id) it.copy(quantity = quantity) else it }
                },
                onCheckout = { pickup, address ->
                    val total = cart.sumOf { it.product.price * it.quantity }
                    if (cart.isEmpty() || total <= 0L) notice = "Корзина пуста"
                    else if (total > balance) notice = "Недостаточно средств для покупки"
                    else if (!pickup && address.isBlank()) notice = "Укажите адрес доставки"
                    else {
                        val purchased = cart.toList()
                        updateBalance(balance - total)
                        val deliveryInfo = if (pickup) "Самовывоз" else "Доставка: ${address.trim()}"
                        shopOrders.add(0, ShopOrder(nextOrderNumber, purchased, total, deliveryInfo, 0))
                        persistShopOrders()
                        addTransaction("Покупка в магазине", "Заказ №$nextOrderNumber · $deliveryInfo", -total)
                        purchased.forEach { item ->
                            if (item.product.id !in purchasedProductIds) purchasedProductIds.add(item.product.id)
                        }
                        persistPurchasedIds()
                        nextOrderNumber++
                        prefs.edit().putInt("next_order_number", nextOrderNumber).apply()
                        cart = emptyList()
                        notice = "Заказ оформлен! ${if (pickup) "Самовывоз выбран." else "Адрес доставки сохранён."} Списано ${total.formatMoney()} ₸. Отзыв можно оставить в карточке купленного товара."
                        activePage = "home"
                        selectedTab = 0
                    }
                }
            )
            else -> when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding), userName, balance, notice,
                    { notice = "" }, { activePage = "transfer"; notice = "" },
                    { selectedTab = 2; notice = "" }, { selectedTab = 3; notice = "" },
                    { activePage = "topup"; formError = ""; notice = "" })
                1 -> BankScreen(Modifier.padding(padding), userName, balance, transactions.toList(),
                    onTransfer = { activePage = "transfer"; notice = "" },
                    onHistory = { activePage = "history" },
                    onTopUp = { activePage = "topup"; formError = ""; notice = "" })
                2 -> PaymentHubScreen(Modifier.padding(padding), onPay = { service -> selectedPaymentService = service; formError = ""; activePage = "payment"; notice = "" },
                    onTransfer = { activePage = "transfer"; notice = "" },
                    onHistory = { activePage = "history" })
                3 -> ShopScreen(
                    Modifier.padding(padding), cart.sumOf { it.quantity },
                    onOpenCart = { activePage = "cart" },
                    onOpenProduct = { selectedProduct = it; activePage = "product" },
                    onOpenOrders = { activePage = "orders" }
                )
                else -> ProfileScreen(Modifier.padding(padding), userName, phone) { logout() }
            }
        }
    }
}

@Composable
private fun BankScreen(
    modifier: Modifier, userName: String, balance: Long, transactions: List<Transaction>,
    onTransfer: () -> Unit, onHistory: () -> Unit, onTopUp: () -> Unit
) {
    LazyColumn(modifier.fillMaxSize().background(PageBackground), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Мой банк", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DarkText) }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Red)) {
                Column(Modifier.padding(22.dp)) {
                    Text("CASPY GOLD · DEMO", color = Color.White.copy(alpha = .85f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))
                    Text("${balance.formatMoney()} ₸", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                    Text(userName.ifBlank { "Владелец счёта" }, color = Color.White)
                    Spacer(Modifier.height(18.dp))
                    Text("••••  ••••  ••••  2048", color = Color.White, fontSize = 16.sp)
                    Text("ДЕМО-КАРТА · НЕ ПЛАТЁЖНОЕ СРЕДСТВО", color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionItem("Пополнить", Icons.Default.AccountBalanceWallet, Modifier.weight(1f), onTopUp)
                ActionItem("Перевести", Icons.Default.Send, Modifier.weight(1f), onTransfer)
                ActionItem("История", Icons.Default.History, Modifier.weight(1f), onHistory)
            }
        }
        item { Text("Последние операции", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        if (transactions.isEmpty()) item { Text("Операций пока нет", color = Color.Gray) }
        items(transactions.take(5)) { tx ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = Red, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tx.title, fontWeight = FontWeight.SemiBold)
                        Text(tx.detail, color = Color.Gray, fontSize = 12.sp)
                    }
                    Text("${if (tx.amount > 0) "+" else ""}${tx.amount.formatMoney()} ₸", color = if (tx.amount < 0) Red else Color(0xFF168348), fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Text("Это демонстрационный счёт. Реальные банковские операции недоступны.", color = Color.Gray, fontSize = 12.sp) }
    }
}

@Composable
private fun PaymentHubScreen(modifier: Modifier, onPay: (String) -> Unit, onTransfer: () -> Unit, onHistory: () -> Unit) {
    val services = listOf("Мобильная связь", "Интернет и ТВ", "Коммунальные услуги", "Штрафы", "Налоги", "Образование", "Билеты и услуги", "Переводы")
    LazyColumn(modifier.fillMaxSize().background(PageBackground), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Платежи", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
        item { Text("Выберите категорию. Оплата выполняется только в демонстрационном режиме.", color = Color.Gray, fontSize = 13.sp) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionItem("Оплатить", Icons.Default.CreditCard, Modifier.weight(1f)) { onPay("Мобильная связь") }
                ActionItem("Переводы", Icons.Default.Send, Modifier.weight(1f), onTransfer)
                ActionItem("История", Icons.Default.History, Modifier.weight(1f), onHistory)
            }
        }
        items(services) { service ->
            Card(Modifier.fillMaxWidth().clickable { if (service == "Переводы") onTransfer() else onPay(service) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).background(Color(0xFFFFE8E8), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Icon(if (service == "Переводы") Icons.Default.Send else Icons.Default.CreditCard, null, tint = Red)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(service, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Red)
                }
            }
        }
    }
}

@Composable
private fun RegistrationScreen(initialPhone: String, onComplete: (String, String) -> Unit) {
    var stage by remember { mutableIntStateOf(0) }
    var phone by remember { mutableStateOf(initialPhone) }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("CASPY", color = Red, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Text(listOf("Добро пожаловать", "Подтверждение номера", "Как вас зовут?")[stage], fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(listOf("Войдите или создайте аккаунт Caspy.", "Введите тестовый код подтверждения.", "Укажите имя для вашего профиля.")[stage], color = Color.Gray)
        Spacer(Modifier.height(28.dp))
        when (stage) {
            0 -> {
                OutlinedTextField(phone, { phone = it; error = "" }, Modifier.fillMaxWidth(), label = { Text("Номер телефона") }, placeholder = { Text("+7 700 123 45 67") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                Spacer(Modifier.height(18.dp))
                PrimaryButton("Продолжить") { if (phone.filter(Char::isDigit).length >= 10) { stage = 1; error = "" } else error = "Введите корректный номер телефона" }
            }
            1 -> {
                OutlinedTextField(code, { code = it.filter(Char::isDigit).take(4); error = "" }, Modifier.fillMaxWidth(), label = { Text("Код подтверждения") }, placeholder = { Text("1234") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Spacer(Modifier.height(8.dp))
                Text("Демо-код: 1234. SMS не отправляется.", color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                PrimaryButton("Подтвердить") { if (code == TEST_CODE) { stage = 2; error = "" } else error = "Неверный код. Используйте 1234." }
                TextButton(onClick = { stage = 0 }) { Text("Изменить номер", color = Red) }
            }
            else -> {
                OutlinedTextField(name, { name = it; error = "" }, Modifier.fillMaxWidth(), label = { Text("Ваше имя") }, singleLine = true)
                Spacer(Modifier.height(18.dp))
                PrimaryButton("Создать аккаунт") { if (name.trim().length >= 2) onComplete(name.trim(), phone.trim()) else error = "Введите имя минимум из двух символов" }
            }
        }
        if (error.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text(error, color = Red) }
        Spacer(Modifier.height(24.dp))
        Text("Учебный прототип. Не является банковским приложением.", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text(text, fontSize = 16.sp) }
}

@Composable
private fun HomeScreen(
    modifier: Modifier, userName: String, balance: Long, notice: String,
    onDismissNotice: () -> Unit, onTransfer: () -> Unit, onPayment: () -> Unit, onShop: () -> Unit,
    onTopUp: () -> Unit
) {
    LazyColumn(modifier.fillMaxSize().background(PageBackground), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("CASPY", color = Red, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Здравствуйте, $userName!", color = Color.Gray, fontSize = 14.sp)
                }
                Icon(Icons.Default.QrCodeScanner, "QR-код", tint = Red, modifier = Modifier.size(44.dp).background(Color.White, CircleShape).padding(10.dp))
            }
        }
        if (notice.isNotBlank()) item {
            Card(Modifier.fillMaxWidth().clickable { onDismissNotice() }, colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8E8))) {
                Text(notice, color = Red, modifier = Modifier.padding(14.dp))
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Red)) {
                Column(Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp)); Text("Мой баланс", color = Color.White)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("${balance.formatMoney()} ₸", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Демонстрационный счёт", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onTopUp, colors = ButtonDefaults.buttonColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                        Text("＋ Пополнить баланс", color = Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Text("Быстрые действия", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionItem("Переводы", Icons.AutoMirrored.Filled.ArrowForward, Modifier.weight(1f), onTransfer)
                ActionItem("Платежи", Icons.Default.CreditCard, Modifier.weight(1f), onPayment)
                ActionItem("Магазин", Icons.Default.ShoppingBag, Modifier.weight(1f), onShop)
            }
        }
        item {
            Card(Modifier.fillMaxWidth().clickable { onPayment() }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Smartphone, null, tint = Red, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Мобильная связь", fontWeight = FontWeight.SemiBold)
                        Text("Пополнение телефона", color = Color.Gray, fontSize = 13.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Red)
                }
            }
        }
        item {
            Text("Магазин", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Card(Modifier.fillMaxWidth().clickable { onShop() }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Товары и предложения", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Электроника, аксессуары и другие товары", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Перейти в магазин →", color = Red, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ActionItem(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, title, tint = Red, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun TopUpScreen(
    modifier: Modifier,
    balance: Long,
    error: String,
    onBack: () -> Unit,
    onTopUp: (Long) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    Column(
        modifier.fillMaxSize().background(Color.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Пополнение баланса", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Text("Текущий баланс: ${balance.formatMoney()} ₸", color = Color.Gray)
        Text("Введите сумму пополнения", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = amountText,
            onValueChange = { value -> amountText = value.filter(Char::isDigit).take(10) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Сумма в тенге") },
            placeholder = { Text("Например, 10000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            trailingIcon = { Text("₸", modifier = Modifier.padding(end = 12.dp), color = Color.Gray) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5000L, 10000L, 25000L).forEach { amount ->
                OutlinedButton(onClick = { amountText = amount.toString() }, modifier = Modifier.weight(1f)) {
                    Text("${amount.formatMoney()} ₸", maxLines = 1)
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = Red)
        PrimaryButton("Пополнить") {
            val amount = amountText.toLongOrNull()
            if (amount == null || amount <= 0L) {
                onTopUp(0L)
            } else {
                onTopUp(amount)
            }
        }
        Text("Демо-пополнение: реальные деньги не списываются. Баланс и операция сохраняются на этом устройстве.", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun TransferScreen(modifier: Modifier, balance: Long, error: String, onBack: () -> Unit, onTransfer: (String, Long) -> Unit) {
    var recipient by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().background(Color.White).padding(20.dp)) {
        BackHeader("Перевод", onBack)
        Spacer(Modifier.height(20.dp))
        Text("Доступно: ${balance.formatMoney()} ₸", color = Color.Gray)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(recipient, { recipient = it }, Modifier.fillMaxWidth(), label = { Text("Телефон или имя получателя") }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(amountText, { amountText = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Сумма в тенге") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Перевести") { onTransfer(recipient.trim(), amountText.toLongOrNull() ?: 0L) }
        if (error.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(error, color = Red) }
        Spacer(Modifier.height(12.dp))
        Text("Операция изменяет только демонстрационный баланс.", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun PaymentScreen(
    modifier: Modifier,
    balance: Long,
    initialService: String,
    error: String,
    onBack: () -> Unit,
    onPay: (String, Long) -> Unit
) {
    var amountText by remember(initialService) { mutableStateOf("") }
    var accountText by remember(initialService) { mutableStateOf("") }
    var localError by remember(initialService) { mutableStateOf("") }
    val accountLabel = when (initialService) {
        "Мобильная связь" -> "Номер телефона"
        "Интернет и ТВ" -> "Номер лицевого счёта / договор"
        "Коммунальные услуги" -> "Номер лицевого счёта"
        "Штрафы" -> "Номер постановления"
        "Налоги" -> "ИИН / номер начисления"
        "Образование" -> "Номер договора / студента"
        "Билеты и услуги" -> "Номер заказа"
        else -> "Номер счёта или договора"
    }
    Column(modifier.fillMaxSize().background(Color.White).padding(20.dp)) {
        BackHeader(initialService, onBack)
        Spacer(Modifier.height(16.dp))
        Text("Доступно: ${balance.formatMoney()} ₸", color = Color.Gray)
        Spacer(Modifier.height(18.dp))
        Text("Оплата: $initialService", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = accountText,
            onValueChange = { accountText = it.take(64); localError = "" },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(accountLabel) },
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit).take(12); localError = "" },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Сумма в тенге") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Оплатить") {
            val amount = amountText.toLongOrNull() ?: 0L
            when {
                accountText.isBlank() -> localError = "Заполните поле: $accountLabel"
                amount <= 0L -> localError = "Введите сумму больше нуля"
                else -> { localError = ""; onPay("$initialService · ${accountText.trim()}", amount) }
            }
        }
        if (localError.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(localError, color = Red) }
        if (error.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(error, color = Red) }
        Spacer(Modifier.height(12.dp))
        Text("Оплата работает только в демонстрационном режиме. Реальные платежи не выполняются.", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun BackHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ShopScreen(modifier: Modifier, cartCount: Int, onOpenCart: () -> Unit, onOpenProduct: (ShopProduct) -> Unit, onOpenOrders: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().background(PageBackground), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Магазин", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("Демонстрационный каталог", color = Color.Gray)
                    }
                    Button(
                        onClick = onOpenCart,
                        colors = ButtonDefaults.buttonColors(containerColor = Red)
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Корзина ($cartCount)")
                    }
                }
                Button(
                    onClick = onOpenOrders,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Red)
                    Spacer(Modifier.width(10.dp))
                    Text("Мои заказы и отслеживание", color = Red, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Red)
                }
            }
        }
        items(shopProducts, key = { it.id }) { product ->
            Card(Modifier.fillMaxWidth().clickable { onOpenProduct(product) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        modifier = Modifier.size(112.dp).background(Color(0xFFF4F4F4), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(product.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(product.description, color = Color.Gray, fontSize = 13.sp, maxLines = 2)
                        Spacer(Modifier.height(8.dp))
                        Text("${product.price.formatMoney()} ₸", color = Red, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { onOpenProduct(product) }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("Подробнее") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailScreen(
    modifier: Modifier,
    product: ShopProduct,
    reviews: List<ProductReview>,
    canReview: Boolean,
    onBack: () -> Unit,
    onAddToCart: () -> Unit,
    onSubmitReview: (Int, String) -> Unit
) {
    var rating by remember(product.id) { mutableIntStateOf(5) }
    var reviewText by remember(product.id) { mutableStateOf("") }
    var reviewError by remember(product.id) { mutableStateOf("") }
    val average = if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()

    LazyColumn(
        modifier.fillMaxSize().background(PageBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BackHeader("Товар", onBack)
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp)) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxWidth().height(240.dp).background(Color(0xFFF4F4F4), RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(product.name, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(product.description, color = Color.Gray)
                    Spacer(Modifier.height(14.dp))
                    Text("${product.price.formatMoney()} ₸", color = Red, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Text("Описание товара", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(product.details, fontSize = 14.sp, lineHeight = 21.sp)
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onAddToCart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                        Text("Добавить в корзину")
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Отзывы покупателей", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (reviews.isEmpty()) "Пока нет отзывов" else "Рейтинг: ${"%.1f".format(java.util.Locale.US, average)} из 5 · ${reviews.size} отзыв(ов)",
                        color = Color.Gray
                    )
                    if (reviews.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        reviews.asReversed().forEach { review ->
                            Divider()
                            Spacer(Modifier.height(8.dp))
                            Text("${review.author} · ${"★".repeat(review.rating)}${"☆".repeat(5 - review.rating)}", fontWeight = FontWeight.SemiBold)
                            Text(review.text, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Оставить отзыв", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (!canReview) {
                        Text("Оставить отзыв можно после покупки этого товара.", color = Color.Gray)
                    } else {
                        Text("Ваша оценка", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            (1..5).forEach { value ->
                                Text(
                                    if (value <= rating) "★" else "☆",
                                    color = if (value <= rating) Red else Color.Gray,
                                    fontSize = 30.sp,
                                    modifier = Modifier.clickable { rating = value }.padding(end = 5.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it; reviewError = "" },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Ваш отзыв") },
                            placeholder = { Text("Расскажите о товаре") },
                            minLines = 3
                        )
                        if (reviewError.isNotBlank()) {
                            Spacer(Modifier.height(6.dp)); Text(reviewError, color = Red)
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (reviewText.trim().length < 3) reviewError = "Напишите отзыв минимум из 3 символов"
                                else {
                                    onSubmitReview(rating, reviewText)
                                    reviewText = ""
                                    reviewError = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Red)
                        ) { Text("Опубликовать отзыв") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartScreen(
    modifier: Modifier,
    items: List<CartItem>,
    balance: Long,
    onBack: () -> Unit,
    onChangeQuantity: (ShopProduct, Int) -> Unit,
    onCheckout: (Boolean, String) -> Unit
) {
    val total = items.sumOf { it.product.price * it.quantity }
    var pickup by remember { mutableStateOf(true) }
    var address by remember { mutableStateOf("") }
    var addressError by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(PageBackground).padding(16.dp)) {
        BackHeader("Корзина", onBack)
        if (items.isEmpty()) {
            Spacer(Modifier.height(32.dp))
            Text("Корзина пуста", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Вернитесь в магазин и добавьте товар.", color = Color.Gray)
        } else {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.product.id }) { item ->
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("${item.product.price.formatMoney()} ₸ за штуку", color = Color.Gray, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onChangeQuantity(item.product, item.quantity - 1) }) {
                                    Text("−", color = Red, fontSize = 24.sp)
                                }
                                Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                TextButton(onClick = { onChangeQuantity(item.product, item.quantity + 1) }) {
                                    Text("+", color = Red, fontSize = 24.sp)
                                }
                                Spacer(Modifier.weight(1f))
                                Text("${(item.product.price * item.quantity).formatMoney()} ₸", color = Red, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onChangeQuantity(item.product, 0) }) {
                                Text("Удалить товар", color = Red)
                            }
                        }
                    }
                }
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Получение заказа", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    pickup = true
                                    addressError = false
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = pickup, onClick = {
                                    pickup = true
                                    addressError = false
                                })
                                Column {
                                    Text("Самовывоз", fontWeight = FontWeight.SemiBold)
                                    Text("Забрать самостоятельно из пункта выдачи", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().clickable { pickup = false }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = !pickup, onClick = { pickup = false })
                                Column {
                                    Text("Доставка по адресу", fontWeight = FontWeight.SemiBold)
                                    Text("Укажите адрес, куда доставить заказ", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            if (!pickup) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = address,
                                    onValueChange = {
                                        address = it
                                        addressError = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Адрес доставки") },
                                    placeholder = { Text("Город, улица, дом, квартира") },
                                    minLines = 2,
                                    isError = addressError,
                                    supportingText = {
                                        if (addressError) Text("Введите адрес доставки", color = Red)
                                        else Text("Например: Алматы, улица Абая, дом 10, кв. 5")
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Баланс: ${balance.formatMoney()} ₸", color = Color.Gray)
            Text("Итого: ${total.formatMoney()} ₸", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (!pickup && address.isBlank()) addressError = true
                    else onCheckout(pickup, address.trim())
                },
                enabled = total > 0L && total <= balance,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Red)
            ) {
                Text(if (pickup) "Подтвердить заказ · Самовывоз" else "Подтвердить заказ · Доставка")
            }
            if (total > balance) {
                Spacer(Modifier.height(8.dp))
                Text("Недостаточно средств на балансе.", color = Red)
            }
            Spacer(Modifier.height(8.dp))
            Text("Демонстрационный заказ: реальные доставка и оплата не выполняются.", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun OrdersScreen(
    modifier: Modifier,
    orders: List<ShopOrder>,
    selectedOrderNumber: Int,
    onBack: () -> Unit,
    onOpenOrder: (Int) -> Unit
) {
    val statuses = listOf("Заказ оформлен", "Собираем заказ", "Передан в доставку", "Доставлен")
    LazyColumn(
        modifier = modifier.fillMaxSize().background(PageBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { BackHeader("Мои заказы", onBack) }
        if (orders.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.ShoppingBag, null, tint = Red, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Заказов пока нет", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "Оформите покупку в магазине, и здесь появится отслеживание.",
                            color = Color.Gray
                        )
                    }
                }
            }
        }
        items(orders, key = { it.number }) { order ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenOrder(order.number) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Заказ №${order.number}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${order.total.formatMoney()} ₸", color = Red, fontWeight = FontWeight.Bold)
                    }
                    Text(order.items.joinToString { "${it.product.name} ×${it.quantity}" }, color = Color.Gray)
                    Text(statuses[order.status.coerceIn(0, statuses.lastIndex)], color = Red, fontWeight = FontWeight.SemiBold)
                    Text(order.deliveryInfo, color = Color.Gray, fontSize = 12.sp)
                    Text("Нажмите, чтобы отследить заказ →", color = Red, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun OrderTrackingScreen(
    modifier: Modifier,
    order: ShopOrder,
    onBack: () -> Unit,
    onAdvanceStatus: () -> Unit
) {
    val statuses = listOf("Заказ оформлен", "Собираем заказ", "Передан в доставку", "Доставлен")
    val descriptions = listOf(
        "Заказ принят системой CASPY.",
        "Товары готовятся к отправке.",
        "Заказ передан курьеру или готов к выдаче.",
        "Заказ отмечен как доставленный."
    )
    LazyColumn(
        modifier = modifier.fillMaxSize().background(PageBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { BackHeader("Отслеживание заказа", onBack) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Заказ №${order.number}", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("${order.total.formatMoney()} ₸", color = Red, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(order.deliveryInfo, color = Color.Gray)
                    HorizontalDivider()
                    statuses.forEachIndexed { index, status ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp).background(
                                    if (index <= order.status) Red else Color(0xFFE0E0E0),
                                    CircleShape
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (index < order.status) "✓" else "${index + 1}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(status, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (index == order.status) descriptions[index]
                                    else if (index < order.status) "Этап завершён" else "Ожидает предыдущего этапа",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("Состав заказа", fontWeight = FontWeight.Bold)
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = item.product.imageUrl,
                                contentDescription = item.product.name,
                                modifier = Modifier.size(54.dp).background(PageBackground, RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(Modifier.weight(1f)) {
                                Text(item.product.name, fontWeight = FontWeight.SemiBold)
                                Text("Количество: ${item.quantity}", color = Color.Gray, fontSize = 12.sp)
                            }
                            Text("${(item.product.price * item.quantity).formatMoney()} ₸", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (order.status < statuses.lastIndex) {
                        OutlinedButton(onClick = onAdvanceStatus, modifier = Modifier.fillMaxWidth()) {
                            Text("Обновить статус (демо)")
                        }
                        Text(
                            "Статусы демонстрационные: реальный курьер и геолокация не подключены.",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    } else {
                        Text("Заказ завершён.", color = Red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(modifier: Modifier, transactions: List<Transaction>) {
    LazyColumn(modifier.fillMaxSize().background(PageBackground), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("История операций", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        items(transactions) { transaction ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (transaction.amount < 0) Icons.Default.Send else Icons.Default.AccountBalanceWallet, null, tint = Red)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(transaction.title, fontWeight = FontWeight.SemiBold)
                        Text(transaction.detail, color = Color.Gray, fontSize = 12.sp)
                    }
                    Text("${if (transaction.amount > 0) "+" else ""}${transaction.amount.formatMoney()} ₸", color = if (transaction.amount < 0) Red else DarkText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier, userName: String, phone: String, onLogout: () -> Unit) {
    Column(modifier.fillMaxSize().background(PageBackground).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(90.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Red, modifier = Modifier.size(54.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(userName, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(phone, color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp)) {
                Text("Тип аккаунта", color = Color.Gray, fontSize = 13.sp)
                Text("Демонстрационный профиль", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onLogout, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp)); Text("Выйти из аккаунта")
        }
        Spacer(Modifier.height(16.dp))
        Text("Caspy — учебный проект, не настоящий банк.", color = Color.Gray, fontSize = 12.sp)
    }
}

private fun Long.formatMoney(): String =
    toString().reversed().chunked(3).joinToString(" ").reversed()
