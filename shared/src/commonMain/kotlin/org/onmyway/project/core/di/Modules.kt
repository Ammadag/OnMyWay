package org.onmyway.project.core.di

import kotlin.time.Clock
import org.koin.dsl.module
import org.onmyway.project.core.database.AppDatabase
import org.onmyway.project.data.local.LocalDataCleaner
import org.onmyway.project.data.remote.AreaRemoteDataSource
import org.onmyway.project.data.remote.BookingRemoteDataSource
import org.onmyway.project.data.remote.ChatRemoteDataSource
import org.onmyway.project.data.remote.CommutePostRemoteDataSource
import org.onmyway.project.data.remote.MatchingRemoteDataSource
import org.onmyway.project.data.remote.ProfileRemoteDataSource
import org.onmyway.project.data.remote.SeatRequestRemoteDataSource
import org.onmyway.project.data.remote.SupabaseAreaRemoteDataSource
import org.onmyway.project.data.remote.SupabaseBookingRemoteDataSource
import org.onmyway.project.data.remote.SupabaseChatRemoteDataSource
import org.onmyway.project.data.remote.SupabaseCommutePostRemoteDataSource
import org.onmyway.project.data.remote.SupabaseMatchingRemoteDataSource
import org.onmyway.project.data.remote.SupabaseProfileRemoteDataSource
import org.onmyway.project.data.remote.SupabaseSeatRequestRemoteDataSource
import org.onmyway.project.data.remote.AccountRemoteDataSource
import org.onmyway.project.data.remote.SafetyRemoteDataSource
import org.onmyway.project.data.remote.SupabaseAccountRemoteDataSource
import org.onmyway.project.data.remote.SupabaseSafetyRemoteDataSource
import org.onmyway.project.data.repository.AccountRepositoryImpl
import org.onmyway.project.data.repository.SafetyRepositoryImpl
import org.onmyway.project.data.repository.PhoneRepositoryImpl
import org.onmyway.project.domain.repository.PhoneRepository
import org.onmyway.project.domain.repository.AccountRepository
import org.onmyway.project.domain.repository.SafetyRepository
import org.onmyway.project.data.remote.VerificationRemoteDataSource
import org.onmyway.project.data.remote.SupabaseVerificationRemoteDataSource
import org.onmyway.project.data.repository.VerificationRepositoryImpl
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.data.remote.ReviewRemoteDataSource
import org.onmyway.project.data.remote.SupabaseReviewRemoteDataSource
import org.onmyway.project.data.repository.ReviewRepositoryImpl
import org.onmyway.project.domain.repository.ReviewRepository
import org.onmyway.project.data.repository.AreaRepositoryImpl
import org.onmyway.project.data.remote.PushRemoteDataSource
import org.onmyway.project.data.remote.SupabasePushRemoteDataSource
import org.onmyway.project.data.repository.AuthRepositoryImpl
import org.onmyway.project.data.repository.PushRepositoryImpl
import org.onmyway.project.data.sync.PushRegistrar
import org.onmyway.project.domain.repository.PushRepository
import org.onmyway.project.navigation.NotificationRouter
import org.onmyway.project.data.repository.BookingRepositoryImpl
import org.onmyway.project.data.repository.ChatRepositoryImpl
import org.onmyway.project.data.repository.CommutePostRepositoryImpl
import org.onmyway.project.data.repository.MatchingRepositoryImpl
import org.onmyway.project.data.repository.ProfileRepositoryImpl
import org.onmyway.project.data.repository.SeatRequestRepositoryImpl
import org.onmyway.project.data.repository.SyncRepositoryImpl
import org.onmyway.project.data.sync.BackgroundSyncRunner
import org.onmyway.project.data.sync.ChatExecutor
import org.onmyway.project.data.sync.CommutePostExecutor
import org.onmyway.project.data.sync.OutboxProcessor
import org.onmyway.project.data.sync.OutboxWriter
import org.onmyway.project.data.sync.RealtimeCoordinator
import org.onmyway.project.data.sync.RetryPolicy
import org.onmyway.project.data.sync.SyncCoordinator
import org.onmyway.project.data.sync.SyncScheduler
import org.onmyway.project.data.sync.SyncSchedulerImpl
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.repository.SyncRepository

val repositoryModule = module {
    single { get<AppDatabase>().myCommutePostDao() }
    single { get<AppDatabase>().feedDao() }
    single { get<AppDatabase>().profileDao() }
    single { get<AppDatabase>().syncOutboxDao() }
    single { get<AppDatabase>().areaDao() }
    single { get<AppDatabase>().seatRequestDao() }
    single { get<AppDatabase>().bookingDao() }
    single { get<AppDatabase>().chatDao() }
    single { LocalDataCleaner(get(), get(), get(), get(), get(), get(), get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get(), { get<PushRepository>() }) }

    // Push notifications
    single<PushRemoteDataSource> { SupabasePushRemoteDataSource(get()) }
    single<PushRepository> {
        val auth = get<AuthRepository>()
        PushRepositoryImpl(get(), get(), isSignedIn = { auth.currentUserId() != null })
    }
    single { PushRegistrar(get(), get(), get(), get()) }
    single { NotificationRouter() }
    single<ProfileRemoteDataSource> { SupabaseProfileRemoteDataSource(get()) }
    single<ProfileRepository> { ProfileRepositoryImpl(get(), get(), Clock.System) }
    single<AreaRemoteDataSource> { SupabaseAreaRemoteDataSource(get()) }
    single<AreaRepository> { AreaRepositoryImpl(get(), get(), Clock.System) }

    // Matching Data
    single<MatchingRemoteDataSource> { SupabaseMatchingRemoteDataSource(get()) }
    single<MatchingRepository> { MatchingRepositoryImpl(get(), get(), Clock.System) }

    // Seat Requests & Bookings Data
    single<BookingRemoteDataSource> { SupabaseBookingRemoteDataSource(get()) }
    single<BookingRepository> { BookingRepositoryImpl(get(), get(), get(), get()) }
    single<SeatRequestRemoteDataSource> { SupabaseSeatRequestRemoteDataSource(get()) }
    single<SeatRequestRepository> { SeatRequestRepositoryImpl(get(), get(), get(), get(), get(), get()) }

    // Chat Data
    single<ChatRemoteDataSource> { SupabaseChatRemoteDataSource(get()) }
    single<ChatRepository> { ChatRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), get(), Clock.System) }

    // Safety Data
    single<SafetyRemoteDataSource> { SupabaseSafetyRemoteDataSource(get()) }
    single<SafetyRepository> { SafetyRepositoryImpl(get(), get(), get(), get()) }
    single<AccountRemoteDataSource> { SupabaseAccountRemoteDataSource(get()) }
    single<AccountRepository> { AccountRepositoryImpl(get(), get(), get(), get()) }

    // Verification Data
    single<VerificationRemoteDataSource> { SupabaseVerificationRemoteDataSource(get()) }
    single<VerificationRepository> { VerificationRepositoryImpl(get(), get(), get(), get(), get()) }
    single<PhoneRepository> { PhoneRepositoryImpl(get(), get(), get(), get()) }

    // Verification review (reviewers only; the server checks)
    single<ReviewRemoteDataSource> { SupabaseReviewRemoteDataSource(get()) }
    single<ReviewRepository> { ReviewRepositoryImpl(get(), get()) }

    // Sync & Outbox
    single { OutboxWriter(get(), get(), get(), get()) }
    single { CommutePostExecutor(get(), get(), Clock.System) }
    single { ChatExecutor(get(), get()) }
    single { RetryPolicy() }
    single { OutboxProcessor(get(), listOf(get<CommutePostExecutor>(), get<ChatExecutor>()), get(), get(), Clock.System) }
    single { SyncCoordinator(get(), get(), get(), get()) }
    single { RealtimeCoordinator(get(), get(), get(), get(), get(), get(), get(), get()) }
    single { BackgroundSyncRunner(get(), get(), get(), get(), get(), get()) }
    single<SyncScheduler> { SyncSchedulerImpl(get(), get()) }
    single<SyncRepository> { SyncRepositoryImpl(get(), get(), get(), Clock.System) }

    // Commute Post Data
    single<CommutePostRemoteDataSource> { SupabaseCommutePostRemoteDataSource(get()) }
    single<CommutePostRepository> {
        CommutePostRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), Clock.System)
    }
}

val useCaseModule = module {
    // Use cases will be added here
}

val featureModule = module {
    // ViewModels/StateHolders will be added here
}

val appModules = listOf(
    coreModule,
    databaseModule,
    networkModule,
    platformModule,
    repositoryModule,
    useCaseModule,
    featureModule
)
