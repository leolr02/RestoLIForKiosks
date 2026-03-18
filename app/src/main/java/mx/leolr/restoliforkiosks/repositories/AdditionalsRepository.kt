package mx.leolr.restoliforkiosks.repositories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import mx.leolr.restoliforkiosks.database.dao.GroupDAO
import mx.leolr.restoliforkiosks.database.dao.OptionDAO
import mx.leolr.restoliforkiosks.database.dao.SubProductDAO
import mx.leolr.restoliforkiosks.database.entities.GroupEntity
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity
import mx.leolr.restoliforkiosks.net.NetworkProvider
import okhttp3.Dispatcher

class AdditionalsRepository(
    private val network: NetworkProvider,
    private val optionsDao: OptionDAO,
    private val groupsDao: GroupDAO,
    private val subProductsDao: SubProductDAO)
{
    fun getProductGroups(productId: Int): Flow<List<GroupEntity>> =
        groupsDao.getProductGroups(productId)

    fun getProductsInGroup(groupId: Int): Flow<List<SubProductEntity>> =
        subProductsDao.getProductsByGroup(groupId)

    fun getProductsForGroups(groups: List<Int>): Flow<List<SubProductEntity>> = subProductsDao.getSubProductsForGroups(groups)

}