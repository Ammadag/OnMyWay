package org.onmyway.project.data.local

import org.onmyway.project.data.local.dao.FeedDao
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.local.dao.SyncOutboxDao

class LocalDataCleaner(
    private val myCommutePostDao: MyCommutePostDao,
    private val feedDao: FeedDao,
    private val profileDao: ProfileDao,
    private val syncOutboxDao: SyncOutboxDao,
) {
    suspend fun clearAll() {
        myCommutePostDao.deleteAllOffers()
        myCommutePostDao.deleteAllRequests()
        myCommutePostDao.deleteAllPosts()
        feedDao.deleteAllPosts()
        feedDao.deleteAllQueries()
        profileDao.deleteAll()
        syncOutboxDao.deleteAll()
    }
}
