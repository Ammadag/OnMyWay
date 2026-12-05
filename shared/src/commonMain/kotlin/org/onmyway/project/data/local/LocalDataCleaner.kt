package org.onmyway.project.data.local

import org.onmyway.project.data.local.dao.BookingDao
import org.onmyway.project.data.local.dao.ChatDao
import org.onmyway.project.data.local.dao.FeedDao
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.local.dao.SeatRequestDao
import org.onmyway.project.data.local.dao.SyncOutboxDao

class LocalDataCleaner(
    private val myCommutePostDao: MyCommutePostDao,
    private val feedDao: FeedDao,
    private val profileDao: ProfileDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val seatRequestDao: SeatRequestDao,
    private val bookingDao: BookingDao,
    private val chatDao: ChatDao,
) {
    suspend fun clearAll() {
        myCommutePostDao.deleteAllOffers()
        myCommutePostDao.deleteAllRequests()
        myCommutePostDao.deleteAllPosts()
        feedDao.deleteAllPosts()
        feedDao.deleteAllQueries()
        profileDao.deleteAll()
        syncOutboxDao.deleteAll()
        seatRequestDao.deleteAll()
        bookingDao.deleteAll()
        chatDao.deleteAllRooms()
        chatDao.deleteAllMessages()
    }
}
