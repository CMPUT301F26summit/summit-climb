package com.example.summit_climb.ui.entrant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.summit_climb.R
import com.example.summit_climb.controller.CampsiteSearchController
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.CampsiteFilter
import com.example.summit_climb.service.QRCodeService
import com.example.summit_climb.service.saveQRCodeToGallery
import com.example.summit_climb.ui.Routes
import com.example.summit_climb.ui.charcoal
import com.example.summit_climb.ui.greyBlue
import com.example.summit_climb.ui.theme.screenBackground
import java.util.Locale
import java.time.LocalDate
import android.widget.Toast
import android.util.Log
import androidx.compose.material.icons.filled.Email


/**
 * The entrant's campsite list screen (Home).
 * Tapping the search box shows the filters (location, start, end, guests) with a Search
 * and a Cancel button.
 * Pressing Search runs the search and hides the filters again.
 * Pressing Cancel hides the filters and buttons without searching
 * If a date is not `YYYY-MM-DD` or end is before the start, a red message shows
 * under filters and Search does nothing until it is fixed.
 * The list only changes when the user presses Search, not while they type.
 * Tapping a campsite opens its details
 *
 * @param navController: app's navigation controller, used to open other screens.
 * @param searchController: finds the campsites to show.
 */
@Composable
fun CampsiteListScreen(
    navController: NavController,
    searchController: CampsiteSearchController
) {
    // What the user is typing right now (not searched yet)
    var keyword by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CampsiteFilter()) }

    // What was searched the last time the user pressed Search
    var searchedKeyword by remember { mutableStateOf("") }
    var searchedFilter by remember { mutableStateOf(CampsiteFilter()) }

    // true while the filter fields and Search button are showing
    var showFilters by remember { mutableStateOf(false) }

    // red message about the dates, set when Search is pressed with bad dates
    var dateError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val qrService = remember { QRCodeService() }

    var scanErrorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var pendingQrText by remember {
        mutableStateOf<String?>(null)
    }

    var isCheckingCampsite by remember {
        mutableStateOf(false)
    }

    var foundCampsite by remember {
        mutableStateOf<Campsite?>(null)
    }

    val campsites = searchController.search(searchedKeyword, searchedFilter)

    LaunchedEffect(searchController.isCampsitesLoaded, pendingQrText) {
        val qrText = pendingQrText

        if (qrText != null && searchController.isCampsitesLoaded) {
            val campsite = searchController.getCampFromQR(qrText)

            isCheckingCampsite = false
            pendingQrText = null

            if (campsite != null) {
                foundCampsite = campsite
            } else {
                scanErrorMessage = "No campsite found for this QR code."
            }

        }
    }

    // opens Google's QR scanner and looks up the scanned campsite.
    val startQrScan = {
        qrService.scanCampsite(
            context = context,

            onScan = { qrText ->
                pendingQrText = qrText
                isCheckingCampsite = !searchController.isCampsitesLoaded
            },
            onError = { error ->
                isCheckingCampsite = false
                pendingQrText = null
                scanErrorMessage = error
            },
            onCancel = {
                isCheckingCampsite = false
                pendingQrText = null
                // The entrant cancelled scanning. Stay on the home page.
            }
        )
    }

    CampsiteListContent(
        keyword = keyword,
        onKeywordChange = { keyword = it },
        filter = filter,
        onFilterChange = {
            filter = it
            dateError = null   // hide the old message while the user fixes the dates
        },
        dateError = dateError,
        showFilters = showFilters,
        onSearchBoxTapped = { showFilters = true },
        onSearchClick = {
            // Only search when dates make sense. Otherwise filters stay open and show red date message.
            val dateProblem = dateFilterError(filter)
            dateError = dateProblem
            if (dateProblem == null) {
                searchedKeyword = keyword
                searchedFilter = filter
                showFilters = false
            }
        },
        onCancelClick = {
            // Throw what was typed since the last search and close  filters.
            keyword = searchedKeyword
            filter = searchedFilter
            dateError = null
            showFilters = false
        },
        campsites = campsites,
        onCampsiteClick = { campsite ->
            navController.navigate(Routes.campsiteDetails(campsite.id))
        },
        onScanClick = {
            scanErrorMessage = null
            startQrScan()
        },
        onNotificationsClick = {
            navController.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true }
        },
        onMessagesClick = {navController.navigate(Routes.MESSAGES) { launchSingleTop = true }},

        onBackClick = {
            Log.d("BackTest", "back tapped")
            navController.navigate(Routes.HOME_SCREEN) {
                popUpTo(Routes.HOME_SCREEN) { inclusive = false }
                launchSingleTop = true
            }
        }

    )

    // dialog 1: shown while waiting for campsite data
    if (isCheckingCampsite) {
        CheckingCampsiteDialog()
    }

    // dialog 2: shown when a matching campsite is found
    foundCampsite?.let { campsite ->
        CampsiteFoundDialog(
            campsiteName = campsite.name,
            imageUrl = campsite.promoImageUrl,
            onShowDetails = {
                foundCampsite = null
                navController.navigate(
                    Routes.campsiteDetails(campsite.id)
                )
            },
            onSaveQrCode = {
                val qrBitmap = qrService.generateQRCode(campsite.id)

                val saved = saveQRCodeToGallery(
                    context = context,
                    bitmap = qrBitmap,
                    fileName = "campsite_${campsite.id}"
                )

                Toast.makeText(
                    context,
                    if (saved) "QR code saved to gallery!"
                    else "Could not save QR code.",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = {
                foundCampsite = null
            }
        )
    }

    // dialog 3: shown when the QR code cannot be matched to a campsite
    scanErrorMessage?.let { errorMessage ->
        CampsiteNotFoundDialog(
            errorMessage = errorMessage,
            onTryAgain = {
                scanErrorMessage = null
                startQrScan()
            },
            onDismiss = {
                scanErrorMessage = null
            }
        )
    }
}

/**
 * The layout of [CampsiteListScreen].
 *
 * @param keyword: text in search box.
 * @param onKeywordChange: called with new text when the user types in search box.
 * @param filter: location, date range and number of guests user has typed.
 * @param onFilterChange: called with updated filter when user changes a filter field.
 * @param dateError: red message about the dates
 * @param showFilters: `true` to show filter fields and Search button.
 * @param onSearchBoxTapped: called when user taps search box.
 * @param onSearchClick: called when user presses Search.
 * @param onCancelClick: called when user presses Cancel next to Search.
 * @param campsites: campsites to list.
 * @param onCampsiteClick: called with campsite the user tapped.
 * @param onScanClick: called when user taps the QR scan button.
 * @param onNotificationsClick: called when the user taps bell.
 * @param onBackClick: called when user taps back button.
 * @param onMessagesClick: called when user taps messages button.
 */
@Composable
fun CampsiteListContent(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    filter: CampsiteFilter,
    onFilterChange: (CampsiteFilter) -> Unit,
    dateError: String? = null,
    showFilters: Boolean,
    onSearchBoxTapped: () -> Unit,
    onSearchClick: () -> Unit,
    onCancelClick: () -> Unit = {},
    campsites: List<Campsite>,
    onCampsiteClick: (Campsite) -> Unit,
    onScanClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onBackClick: () -> Unit = {},
    onMessagesClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    // Runs a search.
    val runSearch = {
        focusManager.clearFocus()
        onSearchClick()
    }
    // Closes filters.
    val cancelSearch = {
        focusManager.clearFocus()
        onCancelClick()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(screenBackground)
    ) {
        Image(
            painter = painterResource(R.drawable.mountain_header),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 35.dp,
                    bottom = 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            CampsiteListHeader(
                onNotificationsClick = onNotificationsClick,
                onBackClick = onBackClick,
                onMessagesClick = onMessagesClick
            )

            SearchRow(
                keyword = keyword,
                onKeywordChange = onKeywordChange,
                onSearchBoxTapped = onSearchBoxTapped,
                onKeyboardSearch = runSearch,
                onScanClick = onScanClick
            )

            if (showFilters) {
                FilterFields(
                    filter = filter,
                    onFilterChange = onFilterChange,
                    onSearchClick = runSearch,
                    onCancelClick = cancelSearch,
                    dateError = dateError
                )
            }

            if (campsites.isEmpty()) {
                Text(CampsiteListText.NO_RESULTS, color = charcoal)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(campsites) { campsite ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(CampsiteListTags.campsiteCard(campsite.id))
                            .clickable { onCampsiteClick(campsite) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, greyBlue)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = campsite.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.SansSerif,
                                color = Color(0xFF245C86)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        campsite.location,
                                        color = Color(0xFF597A94),
                                        fontSize = 13.sp
                                    )

                                    Text(
                                        "Up to ${campsite.maxOccupancy} guests",
                                        fontSize = 12.sp
                                    )
                                }

                                Text(
                                    formatCampsiteRating(campsite),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF245C86)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top row has title  and the notifications bell
 *
 * @param onNotificationsClick: called when user taps bell.
 * @param onBackClick: called when user taps back button.
 * @param onMessagesClick: called when the user taps the messages button.
 */
@Composable
fun CampsiteListHeader(
    onNotificationsClick: () -> Unit,
    onBackClick: () -> Unit = {},
    onMessagesClick: () -> Unit = {}
){
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }

        Text(
            text = CampsiteListText.TITLE,
            fontFamily = FontFamily.SansSerif,
            fontSize = 26.sp,
            style = MaterialTheme.typography.headlineSmall,
            color = Color(0xFF1C3348),
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .padding(12.dp)
        )
        IconButton(
            onClick = onMessagesClick,
            modifier = Modifier.testTag("messagesButton")
        ) {
            Icon(
                imageVector = Icons.Default.Email,
                contentDescription = "Messages",
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }
        IconButton(
            onClick = onNotificationsClick,
            modifier = Modifier.testTag(CampsiteListTags.NOTIFICATIONS_BUTTON)
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = CampsiteListText.NOTIFICATIONS,
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * The search box with QR scan button
 *
 * @param keyword: text in search box.
 * @param onKeywordChange: called with new text when user types.
 * @param onSearchBoxTapped: called when search box gets focus (user tapped it).
 * @param onKeyboardSearch: called when user presses keyboard's search key.
 * @param onScanClick: called when user taps QR scan button.
 */
@Composable
fun SearchRow(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    onSearchBoxTapped: () -> Unit,
    onKeyboardSearch: () -> Unit,
    onScanClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = keyword,
            onValueChange = onKeywordChange,
            placeholder = { Text(CampsiteListText.SEARCH_HINT, color = charcoal) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = charcoal
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White,
                focusedTextColor = charcoal,
                unfocusedTextColor = charcoal
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onKeyboardSearch() }),
            modifier = Modifier
                .weight(1f)
                .testTag(CampsiteListTags.SEARCH_BOX)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        onSearchBoxTapped()
                    }
                }
        )
        IconButton(
            onClick = onScanClick,
            modifier = Modifier.testTag(CampsiteListTags.SCAN_BUTTON)
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = CampsiteListText.SCAN_QR,
                tint = Color.Black,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Search and Cancel buttons shown only while user is searching.
 *
 * @param filter: location, date range and number of guests user has typed.
 * @param onFilterChange: called with updated filter when user changes a field.
 * @param onSearchClick: called when user presses Search.
 * @param onCancelClick: called when user presses Cancel.
 * @param dateError: red message about the dates
 */
@Composable
fun FilterFields(
    filter: CampsiteFilter,
    onFilterChange: (CampsiteFilter) -> Unit,
    onSearchClick: () -> Unit,
    onCancelClick: () -> Unit = {},
    dateError: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = filter.location,
            onValueChange = { onFilterChange(filter.copy(location = it)) },
            label = { Text("Location") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CampsiteListTags.LOCATION_INPUT),
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White,
                focusedTextColor = charcoal,
                unfocusedTextColor = charcoal
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = filter.startDate,
                onValueChange = { onFilterChange(filter.copy(startDate = it)) },
                label = { Text("Start (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag(CampsiteListTags.START_DATE_INPUT),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White,
                    focusedTextColor = charcoal,
                    unfocusedTextColor = charcoal
                )
            )
            OutlinedTextField(
                value = filter.endDate,
                onValueChange = { onFilterChange(filter.copy(endDate = it)) },
                label = { Text("End (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag(CampsiteListTags.END_DATE_INPUT),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White,
                    focusedTextColor = charcoal,
                    unfocusedTextColor = charcoal
                )
            )
        }
        OutlinedTextField(
            value = if (filter.guests == 0) "" else filter.guests.toString(),
            onValueChange = { onFilterChange(filter.copy(guests = it.toIntOrNull() ?: 0)) },
            label = { Text("Number of guests") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CampsiteListTags.GUESTS_INPUT),
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White,
                focusedTextColor = charcoal,
                unfocusedTextColor = charcoal
            )
        )
        OutlinedTextField(
            value = filter.tag,
            onValueChange = { onFilterChange(filter.copy(tag = it)) },
            label = { Text(
                text = "Filter by Tag (e.g. cold, lake)"
            )},
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tagInput"),
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White,
                focusedTextColor = charcoal,
                unfocusedTextColor = charcoal
            )
        )
        // red message when a date is wrong
        if (dateError != null) {
            Text(
                text = dateError,
                color = Color.Red,
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .testTag(CampsiteListTags.DATE_ERROR)
            )
        }

        // Search and Cancel
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSearchClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = greyBlue,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(CampsiteListTags.SEARCH_BUTTON)
            ) {
                Text(CampsiteListText.SEARCH_BUTTON)
            }
            Button(
                onClick = onCancelClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(CampsiteListTags.CANCEL_BUTTON)
            ) {
                Text(CampsiteListText.CANCEL_BUTTON)
            }
        }
    }
}

/**
 * Checks the dates typed in the filter.
 *
 * @param filter: what the user typed.
 * @return the problem to show, or `null` if the dates are fine.
 */
fun dateFilterError(filter: CampsiteFilter): String? {
    val startText = filter.startDate.trim()
    val endText = filter.endDate.trim()

    // no dates at all is fine
    if (startText.isEmpty() && endText.isEmpty()) {
        return null
    }

    //  an end date needs a start date
    if (startText.isEmpty()) {
        return CampsiteListText.START_DATE_NEEDED
    }

    //both dates must be real YYYY-MM-DD dates
    val start = parseFilterDate(startText) ?: return CampsiteListText.DATE_FORMAT
    if (endText.isEmpty()) {
        return null
    }
    val end = parseFilterDate(endText) ?: return CampsiteListText.DATE_FORMAT

    // Step 4: the end can't be before the start
    if (end.isBefore(start)) {
        return CampsiteListText.END_BEFORE_START
    }
    return null
}

/**
 * Reads one `YYYY-MM-DD` date.
 * @return date or `null`
 */
private fun parseFilterDate(text: String): LocalDate? {
    return try {
        LocalDate.parse(text)
    } catch (e: Exception) {
        null
    }
}

/**
 * Formats a campsite's rating for display.
 *
 * @return for example "Rating: 4.5 ★" or "No ratings yet" if nobody has rated it.
 * @param campsite: campsite whose rating is displayed.
 */
fun formatCampsiteRating(campsite: Campsite): String {
    if (campsite.ratings.isEmpty()) {
        return "No ratings yet"
    }
    val roundedRating = String.format(Locale.US, "%.1f", campsite.avgRating)
    return "Rating: $roundedRating ★"
}

/** Text shown on [CampsiteListScreen]. Tests compare against these. */
object CampsiteListText {
    // Screen title at top.
    const val TITLE = "Find Your Next Campsite"

    // Gray hint inside empty search box.
    const val SEARCH_HINT = "Search by name or keyword"

    // Label of button that runs the search.
    const val SEARCH_BUTTON = "Search"

    // Label of button that closes the filters without searching.
    const val CANCEL_BUTTON = "Cancel"

    // Red messages under filters when a date is wrong.
    const val DATE_FORMAT = "Dates must look like 2026-12-01 (YYYY-MM-DD)."
    const val START_DATE_NEEDED = "Enter a start date too."
    const val END_BEFORE_START = "The end date can't be before the start date."

    // Read by screen readers
    const val NOTIFICATIONS = "Notifications"
    const val SCAN_QR = "Scan QR code"

    // Shown when no campsites match search.
    const val NO_RESULTS = "No campsites match your search."
}

/** Test tags on [CampsiteListScreen]. for UI tests */
object CampsiteListTags {
    const val SEARCH_BOX = "searchBox"
    const val SCAN_BUTTON = "scanButton"
    const val NOTIFICATIONS_BUTTON = "notificationsButton"
    const val LOCATION_INPUT = "locationInput"
    const val START_DATE_INPUT = "startDateInput"
    const val END_DATE_INPUT = "endDateInput"
    const val GUESTS_INPUT = "guestsInput"
    const val SEARCH_BUTTON = "searchButton"
    const val CANCEL_BUTTON = "cancelButton"
    const val DATE_ERROR = "dateError"

    /**
     * Tag of one campsite's card in list.
     *
     * @param campsiteId: ID of the campsite.
     * @return for example `"campsiteCard_sample-cedar-valley"`.
     * @return for example `"campsiteCard_abc123"`.
     */
    fun campsiteCard(campsiteId: String): String {
        return "campsiteCard_$campsiteId"
    }
}

