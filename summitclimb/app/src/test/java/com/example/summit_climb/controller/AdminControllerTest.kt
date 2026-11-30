package com.example.summit_climb.controller

import com.example.summit_climb.data.AdminProfilesRepository
import com.example.summit_climb.data.CampsiteRepository
import com.example.summit_climb.data.UserRepository
import com.example.summit_climb.model.AdminProfileView
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.ListingStatus
import com.example.summit_climb.model.User
import com.example.summit_climb.model.UserRole
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/**
 * Purpose: unit tests for [AdminController].
 * The signed-in user is [ADMIN_ID] unless a test changes [signedInId].
 */
class AdminControllerTest {

    private lateinit var profilesRepository: AdminProfilesRepository
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var userRepository: UserRepository
    private lateinit var controller: AdminController

    /** Who the controller thinks is signed in. `null` means nobody. */
    private var signedInId: String? = ADMIN_ID

    @Before
    fun setUp() {
        profilesRepository = mock()
        campsiteRepository = mock()
        userRepository = mock()
        signedInId = ADMIN_ID

        controller = AdminController(
            repository = profilesRepository,
            campsiteRepository = campsiteRepository,
            userRepository = userRepository,
            currentUserId = { signedInId }
        )
    }

    // sample data

    /** profile row like Manage Profiles screen shows. */
    private fun profile(
        id: String,
        name: String = "Alex",
        email: String = "alex@example.com",
        active: Boolean = true,
        flagged: Boolean = false,
        imageUrl: String = ""
    ): AdminProfileView {
        return AdminProfileView(
            id = id,
            name = name,
            email = email,
            profileImageUrl = imageUrl,
            activeProfile = active,
            reservations = 0,
            listings = 0,
            flagged = flagged
        )
    }

    /** A campsite with everything filled in, so AdminFlagging finds nothing missing. */
    private fun completeCampsite(
        id: String,
        name: String = "Cedar Valley",
        status: ListingStatus = ListingStatus.APPROVED,
        flagged: Boolean = false
    ): Campsite {
        return Campsite(
            id = id,
            name = name,
            location = "Banff, AB",
            latitude = 51.17,
            longitude = -115.57,
            price = 40.0,
            promoImageUrl = "https://example.com/$id.jpg",
            availableDates = listOf("2026-12-01"),
            listingStatus = status,
            flagged = flagged,
            adminNotes = "notes for $id"
        )
    }

    /** Makes mocked UserRepository return [user] from getUser. */
    private fun signedInUserIs(user: User) {
        doAnswer { invocation ->
            val onResult = invocation.getArgument<(User) -> Unit>(1)
            onResult(user)
            null
        }.whenever(userRepository).getUser(any(), any())
    }

    // checkAdmin

    @Test
    fun checkAdmin_nobodySignedIn_returnsFalse() {
        signedInId = null
        var result: Boolean? = null

        controller.checkAdmin { isAdmin -> result = isAdmin }

        Assert.assertEquals(false, result)
        verifyNoInteractions(userRepository)
    }

    @Test
    fun checkAdmin_userWithAdminRole_returnsTrue() {
        signedInUserIs(User(userId = ADMIN_ID, roles = listOf(UserRole.ENTRANT, UserRole.ADMIN)))
        var result: Boolean? = null

        controller.checkAdmin { isAdmin -> result = isAdmin }

        Assert.assertEquals(true, result)
        verify(userRepository).getUser(eq(ADMIN_ID), any())
    }

    @Test
    fun checkAdmin_userWithoutAdminRole_returnsFalse() {
        signedInUserIs(User(userId = ADMIN_ID, roles = listOf(UserRole.ENTRANT, UserRole.OWNER)))
        var result: Boolean? = null

        controller.checkAdmin { isAdmin -> result = isAdmin }

        Assert.assertEquals(false, result)
    }

    //  updateProfiles

    @Test
    fun updateProfiles_returnsTheRepositoryStopFunction() {
        var stopped = false
        val stopFunction: () -> Unit = { stopped = true }
        whenever(profilesRepository.updateChanges(any(), any())).thenReturn(stopFunction)

        val stopUpdating = controller.updateProfiles(onProfiles = {}, onError = {})
        stopUpdating()

        Assert.assertTrue(stopped)
    }

    // setActive

    @Test
    fun setActive_deactivatingOwnAccount_isRefused() {
        var failure: Exception? = null

        controller.setActive(profile(ADMIN_ID), active = false) { error -> failure = error }

        Assert.assertEquals(AdminController.MESSAGE_CANNOT_DEACTIVATE_SELF, failure?.message)
        verify(profilesRepository, never()).setActive(any(), any(), any())
    }

    @Test
    fun setActive_deactivatingAnotherAccount_savesIt() {
        controller.setActive(profile("user1"), active = false)

        verify(profilesRepository).setActive(eq("user1"), eq(false), any())
    }

    @Test
    fun setActive_reactivatingOwnAccount_isAllowed() {
        controller.setActive(profile(ADMIN_ID, active = false), active = true)

        verify(profilesRepository).setActive(eq(ADMIN_ID), eq(true), any())
    }

    // setFlagged

    @Test
    fun setFlagged_savesTheNewFlagForThatProfile() {
        controller.setFlagged(profile("user1"), flagged = true)

        verify(profilesRepository).setFlagged(eq("user1"), eq(true), any())
    }

    // removeOwner

    @Test
    fun removeOwner_deletesTheOwnersListings() {
        controller.removeOwner(profile("owner1"))

        verify(campsiteRepository).deleteListing("owner1")
    }

    // deleteProfile

    @Test
    fun deleteProfile_ownAccount_isRefused() {
        var result: String? = "not called"

        controller.deleteProfile(profile(ADMIN_ID)) { problem -> result = problem }

        Assert.assertEquals(AdminController.MESSAGE_CANNOT_DELETE_SELF, result)
        verify(userRepository, never()).deleteUser(any(), any())
    }

    @Test
    fun deleteProfile_anotherAccount_deletesThatUserWithTheirImage() {
        doAnswer { invocation ->
            val onDone = invocation.getArgument<(Boolean) -> Unit>(1)
            onDone(true)
            null
        }.whenever(userRepository).deleteUser(any(), any())
        var result: String? = "not called"

        controller.deleteProfile(profile("user1", imageUrl = "https://example.com/u1.jpg")) { problem ->
            result = problem
        }

        Assert.assertNull(result)
        val deletedUser = argumentCaptor<User>()
        verify(userRepository).deleteUser(deletedUser.capture(), any())
        Assert.assertEquals("user1", deletedUser.firstValue.userId)
        Assert.assertEquals("https://example.com/u1.jpg", deletedUser.firstValue.profileImageUrl)
    }

    @Test
    fun deleteProfile_firestoreFails_reportsDeleteFailed() {
        doAnswer { invocation ->
            val onDone = invocation.getArgument<(Boolean) -> Unit>(1)
            onDone(false)
            null
        }.whenever(userRepository).deleteUser(any(), any())
        var result: String? = null

        controller.deleteProfile(profile("user1")) { problem -> result = problem }

        Assert.assertEquals(AdminController.MESSAGE_DELETE_FAILED, result)
    }

    // campsites

    @Test
    fun allCampsites_returnsEveryCampsiteFromTheRepository() {
        val campsites = listOf(completeCampsite("c1"), completeCampsite("c2", status = ListingStatus.PENDING))
        whenever(campsiteRepository.campsite).thenReturn(campsites)

        Assert.assertEquals(campsites, controller.allCampsites())
    }

    @Test
    fun approveCampsite_setsStatusToApprovedAndKeepsNotes() {
        val campsite = completeCampsite("c1", status = ListingStatus.PENDING)
        doAnswer { invocation ->
            val onDone = invocation.getArgument<(Boolean) -> Unit>(3)
            onDone(true)
            null
        }.whenever(campsiteRepository).updateListingStatus(any(), any(), any(), any())
        var saved: Boolean? = null

        controller.approveCampsite(campsite) { result -> saved = result }

        Assert.assertEquals(true, saved)
        verify(campsiteRepository).updateListingStatus(
            eq("c1"),
            eq(ListingStatus.APPROVED),
            eq("notes for c1"),
            any()
        )
    }

    @Test
    fun deactivateCampsite_setsStatusToHidden() {
        val campsite = completeCampsite("c1")

        controller.deactivateCampsite(campsite)

        verify(campsiteRepository).updateListingStatus(
            eq("c1"),
            eq(ListingStatus.HIDDEN),
            eq("notes for c1"),
            any()
        )
    }

    @Test
    fun removeCampsite_deletesThatCampsite() {
        controller.removeCampsite(completeCampsite("c1"))

        verify(campsiteRepository).deleteCamp(eq("c1"), any())
    }

    @Test
    fun setCampsiteFlagged_savesTheNewFlag() {
        controller.setCampsiteFlagged(completeCampsite("c1"), flagged = true)

        verify(campsiteRepository).setFlagged(eq("c1"), eq(true), any())
    }

    // removeReview

    @Test
    fun removeReview_emptyIds_failsWithoutCallingFirestore() {
        var saved: Boolean? = null

        controller.removeReview("", "res1", removeStars = false) { result -> saved = result }

        Assert.assertEquals(false, saved)
        verifyNoInteractions(campsiteRepository)
    }

    @Test
    fun removeReview_textOnly_asksRepositoryToKeepStars() {
        controller.removeReview("c1", "res1", removeStars = false)

        verify(campsiteRepository).removeReview(eq("c1"), eq("res1"), eq(false), any())
    }

    @Test
    fun removeReview_wholeRating_asksRepositoryToRemoveStars() {
        doAnswer { invocation ->
            val onDone = invocation.getArgument<(Boolean) -> Unit>(3)
            onDone(true)
            null
        }.whenever(campsiteRepository).removeReview(any(), any(), any(), any())
        var saved: Boolean? = null

        controller.removeReview("c1", "res1", removeStars = true) { result -> saved = result }

        Assert.assertEquals(true, saved)
        verify(campsiteRepository).removeReview(eq("c1"), eq("res1"), eq(true), any())
    }

    // runFlagging

    @Test
    fun runFlagging_flagsOnlyIncompleteUsersAndCampsitesThatAreNotFlaggedYet() {
        // firestore has these users
        val completeUser =
            User(userId = "u1", name = "Alex", email = "a@x.com", phoneNumber = "7801234567")
        val noPhoneUser = User(userId = "u2", name = "Sam", email = "s@x.com")
        val alreadyFlaggedUser = User(userId = "u3", name = "", email = "", flagged = true)
        doAnswer { invocation ->
            val onResult = invocation.getArgument<(List<User>) -> Unit>(0)
            onResult(listOf(completeUser, noPhoneUser, alreadyFlaggedUser))
            null
        }.whenever(profilesRepository).loadAllUsers(any(), any())

        // firestore has these campsites
        val completeCamp = completeCampsite("c1")
        val noImageCamp = completeCampsite("c2").copy(promoImageUrl = "")
        val alreadyFlaggedCamp = completeCampsite("c3").copy(price = 0.0, flagged = true)
        doAnswer { invocation ->
            val onResult = invocation.getArgument<(List<Campsite>) -> Unit>(0)
            onResult(listOf(completeCamp, noImageCamp, alreadyFlaggedCamp))
            null
        }.whenever(campsiteRepository).loadAllCampsites(any(), any())

        // run
        var result: AdminFlagging.FlagResult? = null
        controller.runFlagging(onDone = { result = it })

        // only new problems are saved
        verify(profilesRepository).setFlagged(eq("u2"), eq(true), any())
        verify(profilesRepository, never()).setFlagged(eq("u1"), any(), any())
        verify(profilesRepository, never()).setFlagged(eq("u3"), any(), any())

        verify(campsiteRepository).setFlagged(eq("c2"), eq(true), any())
        verify(campsiteRepository, never()).setFlagged(eq("c1"), any(), any())
        verify(campsiteRepository, never()).setFlagged(eq("c3"), any(), any())

        Assert.assertEquals(
            AdminFlagging.FlagResult(usersFlagged = 1, campsitesFlagged = 1),
            result
        )
    }

    @Test
    fun runFlagging_usersCantLoad_reportsErrorAndSkipsCampsites() {
        doAnswer { invocation ->
            val onError = invocation.getArgument<(Exception) -> Unit>(1)
            onError(Exception("offline"))
            null
        }.whenever(profilesRepository).loadAllUsers(any(), any())
        var error: Exception? = null
        var finished = false

        controller.runFlagging(
            onDone = { finished = true },
            onError = { error = it }
        )

        Assert.assertEquals("offline", error?.message)
        Assert.assertFalse(finished)
        verify(campsiteRepository, never()).loadAllCampsites(any(), any())
    }

    // filterProfiles

    private val alex = profile("1", name = "Alex Moss", email = "alex@example.com")
    private val bea = profile("2", name = "bea Chen", email = "bea@camp.ca", active = false)
    private val chris = profile("3", name = "Chris Lee", email = "chris@camp.ca", flagged = true)
    private val allProfiles = listOf(chris, bea, alex)

    @Test
    fun filterProfiles_noFilters_returnsEveryProfileSortedByName() {
        val result = AdminController.filterProfiles(allProfiles)

        Assert.assertEquals(listOf(alex, bea, chris), result)
    }

    @Test
    fun filterProfiles_searchText_matchesNameIgnoringCaseAndSpaces() {
        val result = AdminController.filterProfiles(allProfiles, searchText = "  ALEX ")

        Assert.assertEquals(listOf(alex), result)
    }

    @Test
    fun filterProfiles_searchText_matchesEmail() {
        val result = AdminController.filterProfiles(allProfiles, searchText = "camp.ca")

        Assert.assertEquals(listOf(bea, chris), result)
    }

    @Test
    fun filterProfiles_activeFilter_keepsActiveOrDeactivatedOnly() {
        val active = AdminController.filterProfiles(allProfiles, active = true)
        val deactivated = AdminController.filterProfiles(allProfiles, active = false)

        Assert.assertEquals(listOf(alex, chris), active)
        Assert.assertEquals(listOf(bea), deactivated)
    }

    @Test
    fun filterProfiles_flaggedOnly_keepsFlaggedProfiles() {
        val result = AdminController.filterProfiles(allProfiles, flaggedProfiles = true)

        Assert.assertEquals(listOf(chris), result)
    }

    // filterCampsites

    private val lakeside = completeCampsite("c1", name = "Lakeside Camp", status = ListingStatus.PENDING)
        .copy(location = "Jasper, AB", tags = listOf("lake"))
    private val cedar = completeCampsite("c2", name = "cedar Valley")
    private val summit = completeCampsite("c3", name = "Summit Camp", status = ListingStatus.HIDDEN, flagged = true)
    private val allCampsites = listOf(summit, lakeside, cedar)

    @Test
    fun filterCampsites_noFilters_returnsEveryCampsiteSortedByName() {
        val result = AdminController.filterCampsites(allCampsites)

        Assert.assertEquals(listOf(cedar, lakeside, summit), result)
    }

    @Test
    fun filterCampsites_searchText_matchesKeywordOrLocation() {
        val byTag = AdminController.filterCampsites(allCampsites, searchText = "lake")
        val byLocation = AdminController.filterCampsites(allCampsites, searchText = "jasper")

        Assert.assertEquals(listOf(lakeside), byTag)
        Assert.assertEquals(listOf(lakeside), byLocation)
    }

    @Test
    fun filterCampsites_status_keepsThatStatusOnly() {
        val pending = AdminController.filterCampsites(allCampsites, status = ListingStatus.PENDING)
        val hidden = AdminController.filterCampsites(allCampsites, status = ListingStatus.HIDDEN)

        Assert.assertEquals(listOf(lakeside), pending)
        Assert.assertEquals(listOf(summit), hidden)
    }

    @Test
    fun filterCampsites_flaggedOnly_keepsFlaggedCampsites() {
        val result = AdminController.filterCampsites(allCampsites, flaggedOnly = true)

        Assert.assertEquals(listOf(summit), result)
    }

    companion object {
        private const val ADMIN_ID = "admin-1"
    }
}