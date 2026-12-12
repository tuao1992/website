package com.weldrite.app.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    /**
     * The catalogue page source. Filters are optional (null or ""); [t1]..[t4] are search
     * tokens that must all appear in the product's search text.
     */
    @Query(
        """
        SELECT * FROM products
        WHERE (:groupSlug IS NULL OR groupSlug = :groupSlug)
          AND (:categorySlug IS NULL OR categorySlug = :categorySlug)
          AND (:t1 = '' OR searchText LIKE '%' || :t1 || '%')
          AND (:t2 = '' OR searchText LIKE '%' || :t2 || '%')
          AND (:t3 = '' OR searchText LIKE '%' || :t3 || '%')
          AND (:t4 = '' OR searchText LIKE '%' || :t4 || '%')
        ORDER BY
          CASE WHEN :sort = 'NAME_ASC' THEN sortName END ASC,
          CASE WHEN :sort = 'NAME_DESC' THEN sortName END DESC,
          CASE WHEN :sort = 'NEWEST' THEN id END DESC,
          position ASC
        """,
    )
    fun pagingSource(
        groupSlug: String?,
        categorySlug: String?,
        t1: String,
        t2: String,
        t3: String,
        t4: String,
        sort: String,
    ): PagingSource<Int, ProductEntity>

    @Query("SELECT * FROM products WHERE slug = :slug LIMIT 1")
    fun observeBySlug(slug: String): Flow<ProductEntity?>

    /** Same category first, then the rest of the group. */
    @Query(
        """
        SELECT * FROM products
        WHERE slug != :excludeSlug AND (categorySlug = :categorySlug OR groupSlug = :groupSlug)
        ORDER BY CASE WHEN categorySlug = :categorySlug THEN 0 ELSE 1 END, position
        LIMIT :limit
        """,
    )
    suspend fun related(excludeSlug: String, categorySlug: String, groupSlug: String, limit: Int): List<ProductEntity>

    @Query("SELECT * FROM products ORDER BY id DESC LIMIT :limit")
    fun observeNewest(limit: Int): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Query("SELECT groupSlug, COUNT(*) AS total FROM products GROUP BY groupSlug")
    fun observeGroupCounts(): Flow<List<GroupCount>>

    @Upsert
    suspend fun upsertAll(items: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<Int>)
}

data class GroupCount(val groupSlug: String, val total: Int)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY position")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Upsert
    suspend fun upsertAll(items: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<Int>)
}

@Dao
interface InquiryDao {
    @Query("SELECT * FROM inquiries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(inquiry: InquiryEntity): Long

    @Query("DELETE FROM inquiries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM inquiries")
    suspend fun clear()
}
