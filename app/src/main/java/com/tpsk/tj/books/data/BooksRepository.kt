package com.tpsk.tj.books.data

import com.tpsk.tj.books.model.BookListing
import com.tpsk.tj.common.util.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

interface BooksRepository {
    fun getBooks(): Flow<Resource<List<BookListing>>>
    fun toggleSaveBook(bookId: String): Flow<Resource<Boolean>>
    fun createBookListing(book: BookListing): Flow<Resource<Boolean>>
}

@Singleton
class BooksRepositoryImpl @Inject constructor() : BooksRepository {

    private val booksState = MutableStateFlow(BooksDummyData.sampleBooks)

    override fun getBooks(): Flow<Resource<List<BookListing>>> = flow {
        emit(Resource.Loading())
        delay(300)
        emit(Resource.Success(booksState.value))
    }

    override fun toggleSaveBook(bookId: String): Flow<Resource<Boolean>> = flow {
        val updated = booksState.value.map { book ->
            if (book.id == bookId) book.copy(isSaved = !book.isSaved) else book
        }
        booksState.value = updated
        emit(Resource.Success(true))
    }

    override fun createBookListing(book: BookListing): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading())
        delay(500)
        booksState.value = listOf(book) + booksState.value
        emit(Resource.Success(true))
    }
}
