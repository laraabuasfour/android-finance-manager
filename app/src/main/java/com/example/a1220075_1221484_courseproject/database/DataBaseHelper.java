package com.example.a1220075_1221484_courseproject.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DataBaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "PROJECT_DB.db";
    private static final int DATABASE_VERSION = 4;

    public DataBaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create all tables
    @Override
    public void onCreate(SQLiteDatabase db) {

        // USERS TABLE (user_email is the primary key)
        db.execSQL(
                "CREATE TABLE users (" +
                        "user_email TEXT PRIMARY KEY, " +
                        "first_name TEXT NOT NULL, " +
                        "last_name TEXT NOT NULL, " +
                        "password TEXT NOT NULL" +
                        ");"
        );

        // CATEGORIES TABLE, prevents duplicates for the same user
        db.execSQL(
                "CREATE TABLE categories (" +
                        "category_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "type TEXT NOT NULL CHECK(type IN ('income','expense')), " +
                        "UNIQUE(user_email, name, type), " +
                        "FOREIGN KEY(user_email) REFERENCES users(user_email) ON DELETE CASCADE" +
                        ");"
        );

        // TRANSACTIONS TABLE
        db.execSQL(
                "CREATE TABLE transactions (" +
                        "transaction_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT NOT NULL, " +
                        "category_id INTEGER NOT NULL, " +
                        "amount REAL NOT NULL, " +
                        "date TEXT NOT NULL, " + // store as yyyy-MM-dd
                        "description TEXT, " +
                        "type TEXT NOT NULL CHECK(type IN ('income','expense')), " +
                        "FOREIGN KEY(user_email) REFERENCES users(user_email) ON DELETE CASCADE, " +
                        "FOREIGN KEY(category_id) REFERENCES categories(category_id) ON DELETE CASCADE" +
                        ");"
        );

        // BUDGETS TABLE: Monthly budget limits per category per user
        db.execSQL(
                "CREATE TABLE budgets (" +
                        "budget_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT NOT NULL, " +
                        "category_id INTEGER NOT NULL, " +
                        "limit_amount REAL NOT NULL, " +
                        "month INTEGER NOT NULL CHECK(month BETWEEN 1 AND 12), " +
                        "year INTEGER NOT NULL, " +
                        "UNIQUE(user_email, category_id, month, year), " +
                        "FOREIGN KEY(user_email) REFERENCES users(user_email) ON DELETE CASCADE, " +
                        "FOREIGN KEY(category_id) REFERENCES categories(category_id) ON DELETE CASCADE" +
                        ");"
        );

        // GOALS TABLE
        db.execSQL(
                "CREATE TABLE goals (" +
                        "goal_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "target_amount REAL NOT NULL, " +
                        "current_amount REAL DEFAULT 0, " +
                        "deadline TEXT, " +
                        "created_at TEXT NOT NULL, " +
                        "FOREIGN KEY(user_email) REFERENCES users(user_email) ON DELETE CASCADE" +
                        ");"
        );
    }

    // ===================== USER SECTION =================
    public long insertUser(User user) {
        SQLiteDatabase sqLiteDatabase = getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("user_email", user.getEmail());
        contentValues.put("first_name", user.getFirstName());
        contentValues.put("last_name", user.getLastName());
        contentValues.put("password", user.getPassword());
        return sqLiteDatabase.insert("users", null, contentValues);
    }

    public long checkUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM users WHERE user_email = ? AND password = ?", new String[]{email, password});
        if (cursor.getCount() > 0) {
            cursor.close();
            return 0; // User found
        } else {
            cursor.close();
            return -1; // User not found
        }
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase sqLiteDatabase = getReadableDatabase();
        Cursor cursor = sqLiteDatabase.rawQuery("SELECT * FROM users WHERE user_email = ?", new String[]{email});
        if (cursor.moveToFirst()) {
            User user = new User();
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow("user_email")));
            user.setFirstName(cursor.getString(cursor.getColumnIndexOrThrow("first_name")));
            user.setLastName(cursor.getString(cursor.getColumnIndexOrThrow("last_name")));
            user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow("password")));
            cursor.close();
            return user;
        } else {
            cursor.close();
            return null;
        }
    }

    public long updateUser(String email, String firstName, String lastName, String password) {
        SQLiteDatabase sqLiteDatabase = getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("first_name", firstName);
        contentValues.put("last_name", lastName);
        contentValues.put("password", password);
        return sqLiteDatabase.update("users", contentValues, "user_email = ?", new String[]{email});
    }

    // =======================================================================
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        // Drop old tables if they exist
        db.execSQL("DROP TABLE IF EXISTS goals");
        db.execSQL("DROP TABLE IF EXISTS budgets");
        db.execSQL("DROP TABLE IF EXISTS transactions");
        db.execSQL("DROP TABLE IF EXISTS categories");
        db.execSQL("DROP TABLE IF EXISTS users");

        // Recreate database tables
        onCreate(db);
    }

    // For foreign key
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    // ===================== INCOME SECTION =================

    // Return income categories for the logged in user (used in spinner)
    public Cursor getIncomeCategoriesCursor(String email) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT category_id AS _id, name " +
                        "FROM categories " +
                        "WHERE user_email=? AND type='income' " +
                        "ORDER BY name ASC",
                new String[]{email}
        );
    }

    // Insert a new income transaction into the transactions table
    public long insertIncome(String email, int categoryId,
                             double amount, String date, String description) {

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put("user_email", email);
        cv.put("category_id", categoryId);
        cv.put("amount", amount);
        cv.put("date", date); // yyyy-MM-dd
        cv.put("description", description);
        cv.put("type", "income");

        return db.insert("transactions", null, cv);
    }

    // Return all income transactions for the user sorted by date (latest first)
    public Cursor getAllIncome(String email) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT t.transaction_id AS _id, " +
                        "t.amount, t.date, t.description, t.category_id, " +
                        "c.name AS category_name " +
                        "FROM transactions t " +
                        "JOIN categories c ON t.category_id = c.category_id " +
                        "WHERE t.user_email=? AND t.type='income' " +
                        "ORDER BY t.date DESC",
                new String[]{email}
        );
    }

    // Update income
    public int updateIncome(String email, int transactionId, int categoryId,
                            double amount, String date, String description) {

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put("category_id", categoryId);
        cv.put("amount", amount);
        cv.put("date", date);
        cv.put("description", description);

        return db.update(
                "transactions",
                cv,
                "transaction_id=? AND user_email=? AND type='income'",
                new String[]{String.valueOf(transactionId), email}
        );
    }

    // Delete income
    public int deleteIncome(String email, int transactionId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                "transactions",
                "transaction_id=? AND user_email=? AND type='income'",
                new String[]{String.valueOf(transactionId), email}
        );
    }

    // ===================== EXPENSE SECTION ================

    // Return expense categories for the logged in user (used in spinner)
    public Cursor getExpenseCategoriesCursor(String email) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT category_id AS _id, name " +
                        "FROM categories " +
                        "WHERE user_email=? AND type='expense' " +
                        "ORDER BY name ASC",
                new String[]{email}
        );
    }

    // Insert a new expense transaction into the transactions table
    public long insertExpense(String email, int categoryId,
                              double amount, String date, String description) {

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put("user_email", email);
        cv.put("category_id", categoryId);
        cv.put("amount", amount);
        cv.put("date", date); // yyyy-MM-dd
        cv.put("description", description);
        cv.put("type", "expense");

        return db.insert("transactions", null, cv);
    }

    // Return all expense transactions for the user sorted by date (latest first)
    public Cursor getAllExpenses(String email) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT t.transaction_id AS _id, " +
                        "t.amount, t.date, t.description, t.category_id, " +
                        "c.name AS category_name " +
                        "FROM transactions t " +
                        "JOIN categories c ON t.category_id = c.category_id " +
                        "WHERE t.user_email=? AND t.type='expense' " +
                        "ORDER BY t.date DESC",
                new String[]{email}
        );
    }

    // Update expense
    public int updateExpense(String email, int transactionId, int categoryId,
                             double amount, String date, String description) {

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put("category_id", categoryId);
        cv.put("amount", amount);
        cv.put("date", date);
        cv.put("description", description);

        return db.update(
                "transactions",
                cv,
                "transaction_id=? AND user_email=? AND type='expense'",
                new String[]{String.valueOf(transactionId), email}
        );
    }

    //  Delete expense
    public int deleteExpense(String email, int transactionId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                "transactions",
                "transaction_id=? AND user_email=? AND type='expense'",
                new String[]{String.valueOf(transactionId), email}
        );
    }

    // ===================== HOME SECTION =====================

    // Get total income or expense between two dates (inclusive)
    public double getTotalBetween(String email, String type, String startDate, String endDate) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM transactions " +
                        "WHERE user_email=? AND type=? AND date BETWEEN ? AND ?",
                new String[]{email, type, startDate, endDate}
        );

        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // Get totals grouped by category (for charts and lists)
    public Cursor getCategoryTotalsBetween(String email, String type, String startDate, String endDate) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT c.category_id AS _id, c.name, IFNULL(SUM(t.amount),0) AS total " +
                        "FROM transactions t JOIN categories c ON t.category_id = c.category_id " +
                        "WHERE t.user_email=? AND t.type=? AND t.date BETWEEN ? AND ? " +
                        "GROUP BY c.category_id " +
                        "ORDER BY total DESC",
                new String[]{email, type, startDate, endDate}
        );
    }

    // ===================== DEFAULT CATEGORIES =====================

    /**
     * Ensures only the "Other" category exists for a new user
     * Called during user registration/first login
     * @param email The user's email
     */
    public void ensureOtherCategory(String email) {
        SQLiteDatabase db = getWritableDatabase();

        // Only add "Other" for income
        insertCategoryIfNotExists(db, email, "Other", "income");

        // Only add "Other" for expense
        insertCategoryIfNotExists(db, email, "Other", "expense");
    }

    private void insertCategoryIfNotExists(SQLiteDatabase db,
                                           String email,
                                           String name,
                                           String type) {

        ContentValues cv = new ContentValues();
        cv.put("user_email", email);
        cv.put("name", name);
        cv.put("type", type);

        db.insertWithOnConflict(
                "categories",
                null,
                cv,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    // ===================== CATEGORY MANAGEMENT SECTION =====================

    /**
     * Get all income categories for a specific user as a List of Strings
     * @param userEmail The user's email
     * @return List of category names
     */
    public List<String> getIncomeCategories(String userEmail) {
        List<String> categories = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT name FROM categories WHERE user_email = ? AND type = 'income' ORDER BY name ASC",
                new String[]{userEmail}
        );

        if (cursor.moveToFirst()) {
            do {
                categories.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }

        cursor.close();
        return categories;
    }

    /**
     * Get all expense categories for a specific user as a List of Strings
     * @param userEmail The user's email
     * @return List of category names
     */
    public List<String> getExpenseCategories(String userEmail) {
        List<String> categories = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT name FROM categories WHERE user_email = ? AND type = 'expense' ORDER BY name ASC",
                new String[]{userEmail}
        );

        if (cursor.moveToFirst()) {
            do {
                categories.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }

        cursor.close();
        return categories;
    }

    /**
     * Add a new income category for a user
     * @param userEmail The user's email
     * @param categoryName The category name to add
     * @return true if successful, false otherwise
     */
    public boolean addIncomeCategory(String userEmail, String categoryName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("user_email", userEmail);
        values.put("name", categoryName);
        values.put("type", "income");

        long result = db.insertWithOnConflict("categories", null, values, SQLiteDatabase.CONFLICT_IGNORE);

        return result != -1;
    }

    /**
     * Add a new expense category for a user
     * @param userEmail The user's email
     * @param categoryName The category name to add
     * @return true if successful, false otherwise
     */
    public boolean addExpenseCategory(String userEmail, String categoryName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("user_email", userEmail);
        values.put("name", categoryName);
        values.put("type", "expense");

        long result = db.insertWithOnConflict("categories", null, values, SQLiteDatabase.CONFLICT_IGNORE);

        return result != -1;
    }

    /**
     * Update an existing income category name
     * @param userEmail The user's email
     * @param oldName The current category name
     * @param newName The new category name
     * @return true if successful, false otherwise
     */
    public boolean updateIncomeCategory(String userEmail, String oldName, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("name", newName);

        int rowsAffected = db.update(
                "categories",
                values,
                "user_email = ? AND name = ? AND type = 'income'",
                new String[]{userEmail, oldName}
        );

        return rowsAffected > 0;
    }

    /**
     * Update an existing expense category name
     * @param userEmail The user's email
     * @param oldName The current category name
     * @param newName The new category name
     * @return true if successful, false otherwise
     */
    public boolean updateExpenseCategory(String userEmail, String oldName, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("name", newName);

        int rowsAffected = db.update(
                "categories",
                values,
                "user_email = ? AND name = ? AND type = 'expense'",
                new String[]{userEmail, oldName}
        );

        return rowsAffected > 0;
    }

    /**
     * Delete an income category
     * Note: This will also delete related transactions and budgets due to CASCADE
     * @param userEmail The user's email
     * @param categoryName The category name to delete
     * @return true if successful, false otherwise
     */
    public boolean deleteIncomeCategory(String userEmail, String categoryName) {
        SQLiteDatabase db = this.getWritableDatabase();

        int rowsAffected = db.delete(
                "categories",
                "user_email = ? AND name = ? AND type = 'income'",
                new String[]{userEmail, categoryName}
        );

        return rowsAffected > 0;
    }

    /**
     * Delete an expense category
     * Note: This will also delete related transactions and budgets due to CASCADE
     * @param userEmail The user's email
     * @param categoryName The category name to delete
     * @return true if successful, false otherwise
     */
    public boolean deleteExpenseCategory(String userEmail, String categoryName) {
        SQLiteDatabase db = this.getWritableDatabase();

        int rowsAffected = db.delete(
                "categories",
                "user_email = ? AND name = ? AND type = 'expense'",
                new String[]{userEmail, categoryName}
        );

        return rowsAffected > 0;
    }

    /**
     * Check if a category exists for a user
     * @param userEmail The user's email
     * @param categoryName The category name to check
     * @param type The category type ('income' or 'expense')
     * @return true if category exists, false otherwise
     */
    public boolean categoryExists(String userEmail, String categoryName, String type) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT 1 FROM categories WHERE user_email = ? AND name = ? AND type = ?",
                new String[]{userEmail, categoryName, type}
        );

        boolean exists = cursor.getCount() > 0;
        cursor.close();

        return exists;
    }

    /**
     * Get category ID by name and type
     * @param userEmail The user's email
     * @param categoryName The category name
     * @param type The category type ('income' or 'expense')
     * @return category_id or -1 if not found
     */
    public int getCategoryId(String userEmail, String categoryName, String type) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT category_id FROM categories WHERE user_email = ? AND name = ? AND type = ?",
                new String[]{userEmail, categoryName, type}
        );

        int categoryId = -1;
        if (cursor.moveToFirst()) {
            categoryId = cursor.getInt(0);
        }
        cursor.close();

        return categoryId;
    }

    /**
     * Get the count of transactions using a specific category
     * Useful for warning users before deleting a category
     * @param userEmail The user's email
     * @param categoryName The category name
     * @param type The category type ('income' or 'expense')
     * @return Number of transactions using this category
     */
    public int getTransactionCountForCategory(String userEmail, String categoryName, String type) {
        SQLiteDatabase db = this.getReadableDatabase();

        int categoryId = getCategoryId(userEmail, categoryName, type);
        if (categoryId == -1) return 0;

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM transactions WHERE user_email = ? AND category_id = ?",
                new String[]{userEmail, String.valueOf(categoryId)}
        );

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();

        return count;
    }

    // ===================== BUDGETS SECTION =====================

    // Insert/Update monthly budget (per category, month, year)
    public long upsertBudget(String email, int categoryId, double limitAmount, int month, int year) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", email);
        cv.put("category_id", categoryId);
        cv.put("limit_amount", limitAmount);
        cv.put("month", month);
        cv.put("year", year);

        return db.insertWithOnConflict("budgets", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // Get all budgets for a given month/year
    public Cursor getBudgetsForMonth(String email, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT b.budget_id AS _id, b.category_id, b.limit_amount, b.month, b.year, " +
                        "c.name AS category_name " +
                        "FROM budgets b " +
                        "JOIN categories c ON b.category_id = c.category_id " +
                        "WHERE b.user_email=? AND b.month=? AND b.year=? " +
                        "ORDER BY c.name ASC",
                new String[]{email, String.valueOf(month), String.valueOf(year)}
        );
    }

    // Delete budget by id (scoped by user)
    public int deleteBudget(String email, int budgetId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete("budgets", "budget_id=? AND user_email=?", new String[]{String.valueOf(budgetId), email});
    }

    // Sum of expenses for a category in a specific month/year
    public double getSpentForCategoryMonth(String email, int categoryId, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();

        // Build YYYY-MM prefix
        String ym = String.format(Locale.US, "%04d-%02d", year, month);

        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM transactions " +
                        "WHERE user_email=? AND type='expense' AND category_id=? " +
                        "AND substr(date,1,7)=?",
                new String[]{email, String.valueOf(categoryId), ym}
        );

        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // Get budget limit for category/month/year (0 if none)
    public double getBudgetLimit(String email, int categoryId, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT IFNULL(limit_amount,0) FROM budgets " +
                        "WHERE user_email=? AND category_id=? AND month=? AND year=?",
                new String[]{email, String.valueOf(categoryId), String.valueOf(month), String.valueOf(year)}
        );
        double limit = 0;
        if (c.moveToFirst()) limit = c.getDouble(0);
        c.close();
        return limit;
    }

    // ===================== GOALS SECTION =====================

    // Insert a new goal
    public long insertGoal(String email, String title, double targetAmount, String deadline, String createdAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", email);
        cv.put("title", title);
        cv.put("target_amount", targetAmount);
        cv.put("current_amount", 0);
        cv.put("deadline", deadline);      // can be null
        cv.put("created_at", createdAt);   // yyyy-MM-dd
        return db.insert("goals", null, cv);
    }

    // Get all goals for user
    public Cursor getAllGoals(String email) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT goal_id AS _id, title, target_amount, current_amount, deadline, created_at " +
                        "FROM goals WHERE user_email=? " +
                        "ORDER BY created_at DESC",
                new String[]{email}
        );
    }

    // Update goal main fields (including current_amount)
    public int updateGoal(String email, int goalId, String title, double targetAmount, double currentAmount, String deadline) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("target_amount", targetAmount);
        cv.put("current_amount", currentAmount);
        cv.put("deadline", deadline);

        return db.update("goals", cv, "goal_id=? AND user_email=?", new String[]{String.valueOf(goalId), email});
    }

    // Add amount to current goal amount
    public int addToGoal(String email, int goalId, double addAmount) {
        SQLiteDatabase db = getWritableDatabase();
        return db.compileStatement(
                "UPDATE goals SET current_amount = current_amount + ? " +
                        "WHERE goal_id=? AND user_email=?"
        ).executeUpdateDelete();
    }

    // Delete goal
    public int deleteGoal(String email, int goalId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete("goals", "goal_id=? AND user_email=?", new String[]{String.valueOf(goalId), email});
    }
}