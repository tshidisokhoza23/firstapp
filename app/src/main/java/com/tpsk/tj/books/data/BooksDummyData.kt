package com.tpsk.tj.books.data

import com.tpsk.tj.books.model.BookListing

object BooksDummyData {
    val sampleBooks = listOf(
        BookListing(
            id = "book_1",
            title = "Atomic Habits",
            author = "James Clear",
            category = "Self-Help",
            priceZar = 220.0,
            condition = "Like New",
            format = "Paperback",
            location = "Sandton, Johannesburg",
            sellerName = "Thando Nkosi",
            sellerPhone = "+27 82 111 2233",
            imageUrl = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800",
            synopsis = "An easy & proven way to build good habits & break bad ones. Tiny changes, remarkable results.",
            isbn = "978-0735211292"
        ),
        BookListing(
            id = "book_2",
            title = "Long Walk to Freedom",
            author = "Nelson Mandela",
            category = "Biographies",
            priceZar = 180.0,
            condition = "Good",
            format = "Hardcover",
            location = "Soweto, Johannesburg",
            sellerName = "Sbusiso Radebe",
            sellerPhone = "+27 83 222 3344",
            imageUrl = "https://images.unsplash.com/photo-1543002588-bfa74002ed7e?w=800",
            synopsis = "The exhilarating autobiography of Nelson Mandela, one of the greatest moral and political leaders of our time.",
            isbn = "978-0316548182"
        ),
        BookListing(
            id = "book_3",
            title = "The Intelligent Investor",
            author = "Benjamin Graham",
            category = "Business & Finance",
            priceZar = 250.0,
            condition = "New",
            format = "Paperback",
            location = "Midrand, Gauteng",
            sellerName = "Lethabo Maseko",
            sellerPhone = "+27 82 333 4455",
            imageUrl = "https://images.unsplash.com/photo-1592496431122-2349e0fbc666?w=800",
            synopsis = "The definitive book on value investing. A book of practical counsel that aims to help investors achieve financial goals.",
            isbn = "978-0060555665"
        ),
        BookListing(
            id = "book_4",
            title = "Clean Code: A Handbook of Agile Software Craftsmanship",
            author = "Robert C. Martin",
            category = "Tech & Coding",
            priceZar = 380.0,
            condition = "Like New",
            format = "Paperback",
            location = "Hatfield, Pretoria",
            sellerName = "Pieter Pretorius",
            sellerPhone = "+27 82 444 5566",
            imageUrl = "https://images.unsplash.com/photo-1532012197267-da84d127e765?w=800",
            synopsis = "Even bad code can function. But if code isn't clean, it can bring a development organization to its knees.",
            isbn = "978-0132350884"
        ),
        BookListing(
            id = "book_5",
            title = "Rich Dad Poor Dad",
            author = "Robert T. Kiyosaki",
            category = "Business & Finance",
            priceZar = 0.0, // Free / Swap
            condition = "Good",
            format = "Paperback",
            location = "Tembisa, Gauteng",
            sellerName = "Mpho Mashaba",
            sellerPhone = "+27 82 555 6677",
            imageUrl = "https://images.unsplash.com/photo-1512820790803-83ca734da794?w=800",
            synopsis = "What the rich teach their kids about money that the poor and middle class do not! Willing to swap for any coding or finance book.",
            isbn = "978-1612680194"
        ),
        BookListing(
            id = "book_6",
            title = "Introduction to Algorithms (CLRS 3rd Ed)",
            author = "Cormen, Leiserson, Rivest, Stein",
            category = "Academic & Textbooks",
            priceZar = 450.0,
            condition = "Good",
            format = "Hardcover",
            location = "Pretoria Central, Gauteng",
            sellerName = "University Book Exchange",
            sellerPhone = "+27 12 321 0000",
            imageUrl = "https://images.unsplash.com/photo-1497633762265-9d179a990aa6?w=800",
            synopsis = "Essential computer science textbook covering a broad range of algorithms in depth. Light pencil annotations inside.",
            isbn = "978-0262033848"
        ),
        BookListing(
            id = "book_7",
            title = "The Psychology of Money",
            author = "Morgan Housel",
            category = "Business & Finance",
            priceZar = 195.0,
            condition = "New",
            format = "Paperback",
            location = "Rosebank, Johannesburg",
            sellerName = "Rosebank Books & Coffee",
            sellerPhone = "+27 11 447 8000",
            imageUrl = "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=800",
            synopsis = "Timeless lessons on wealth, greed, and happiness. Doing well with money has a little to do with how smart you are and a lot to do with how you behave.",
            isbn = "978-0857197689"
        ),
        BookListing(
            id = "book_8",
            title = "Python Crash Course (2nd Edition)",
            author = "Eric Matthes",
            category = "Tech & Coding",
            priceZar = 290.0,
            condition = "Like New",
            format = "Paperback",
            location = "Centurion, Pretoria",
            sellerName = "Johan Botha",
            sellerPhone = "+27 82 666 7788",
            imageUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800",
            synopsis = "A hands-on, project-based introduction to programming. Covers basic concepts, Django web dev, and data visualization.",
            isbn = "978-1593279288"
        ),
        BookListing(
            id = "book_9",
            title = "The Lean Startup",
            author = "Eric Ries",
            category = "Business & Finance",
            priceZar = 0.0, // Free / Swap
            condition = "Fair",
            format = "Paperback",
            location = "Soweto, Johannesburg",
            sellerName = "Bantu Ndlovu",
            sellerPhone = "+27 83 777 8899",
            imageUrl = "https://images.unsplash.com/photo-1495446815901-a7297e633e8d?w=800",
            synopsis = "How today's entrepreneurs use continuous innovation to create radically successful businesses. Free for pickup or book swap!",
            isbn = "978-0307887894"
        ),
        BookListing(
            id = "book_10",
            title = "Calculus: Early Transcendentals (8th Ed)",
            author = "James Stewart",
            category = "Academic & Textbooks",
            priceZar = 520.0,
            condition = "Good",
            format = "Hardcover",
            location = "Johannesburg Central",
            sellerName = "Wits Student Union Exchange",
            sellerPhone = "+27 11 717 1000",
            imageUrl = "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?w=800",
            synopsis = "Standard engineering & maths calculus textbook. Full solution set available via PDF link.",
            isbn = "978-1285741550"
        )
    )
}
