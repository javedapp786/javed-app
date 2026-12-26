package com.javed.smartkhata;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class KhataDatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "javed_smart_khata.db";
    private static final int DB_VERSION = 2;

    public static final String TABLE_KHATA = "khata_entries";
    public static final String COL_ID = "id";
    public static final String COL_CUSTOMER = "customer_name";
    public static final String COL_ITEM = "item_details";
    public static final String COL_TYPE = "entry_type";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_DATE = "entry_date";

    public KhataDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        createTable(db);
    }

    private void createTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_KHATA + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CUSTOMER + " TEXT NOT NULL COLLATE NOCASE, " +
                COL_ITEM + " TEXT NOT NULL, " +
                COL_TYPE + " TEXT NOT NULL DEFAULT 'UDHAAR', " +
                COL_AMOUNT + " REAL NOT NULL CHECK(" + COL_AMOUNT + " >= 0), " +
                COL_DATE + " TEXT NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_khata_customer ON " +
                TABLE_KHATA + "(" + COL_CUSTOMER + ")");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Preserve existing records when upgrading the original v1 database.
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_KHATA +
                        " ADD COLUMN " + COL_TYPE + " TEXT NOT NULL DEFAULT 'UDHAAR'");
            } catch (Exception ignored) { }
        }
        createTable(db);
    }

    public long addEntry(String customer, String item, String type, double amount) {
        if (customer == null || customer.trim().isEmpty() ||
                item == null || item.trim().isEmpty() ||
                amount <= 0 || !Double.isFinite(amount)) return -1;

        String today = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(new Date());
        ContentValues values = new ContentValues();
        values.put(COL_CUSTOMER, customer.trim());
        values.put(COL_ITEM, item.trim());
        values.put(COL_TYPE, "JAMA".equals(type) ? "JAMA" : "UDHAAR");
        values.put(COL_AMOUNT, amount);
        values.put(COL_DATE, today);
        return getWritableDatabase().insert(TABLE_KHATA, null, values);
    }

    public String getCustomerKhataText(String customer) {
        StringBuilder out = new StringBuilder();
        double udhaar = 0, jama = 0;
        out.append("کھاتہ: ").append(customer).append("\\n-------------------------\\n");
        try (Cursor c = getReadableDatabase().query(TABLE_KHATA, null,
                COL_CUSTOMER + " = ? COLLATE NOCASE", new String[]{customer.trim()},
                null, null, COL_ID + " DESC")) {
            while (c.moveToNext()) {
                String item = c.getString(c.getColumnIndexOrThrow(COL_ITEM));
                String type = c.getString(c.getColumnIndexOrThrow(COL_TYPE));
                double amount = c.getDouble(c.getColumnIndexOrThrow(COL_AMOUNT));
                String date = c.getString(c.getColumnIndexOrThrow(COL_DATE));
                if ("JAMA".equals(type)) jama += amount; else udhaar += amount;
                out.append(date).append(" | ")
                        .append("JAMA".equals(type) ? "جمع" : "ادھار")
                        .append(" | ").append(item).append(" | ").append(amount).append("\\n");
            }
        }
        out.append("-------------------------\\n");
        out.append("کل ادھار: ").append(money(udhaar)).append("\\n");
        out.append("کل جمع: ").append(money(jama)).append("\\n");
        out.append("باقی: ").append(money(udhaar - jama));
        return out.toString();
    }

    public String getCustomerNames() {
        StringBuilder b = new StringBuilder();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT " + COL_CUSTOMER + " FROM " + TABLE_KHATA +
                        " ORDER BY " + COL_CUSTOMER + " COLLATE NOCASE", null)) {
            while (c.moveToNext()) b.append(c.getString(0)).append("\\n");
        }
        return b.toString().trim();
    }

    public String exportKhataOnlyJson() throws JSONException {
        JSONObject root = new JSONObject();
        JSONArray entries = new JSONArray();
        try (Cursor c = getReadableDatabase().query(TABLE_KHATA, null,
                null, null, null, null, COL_ID + " ASC")) {
            while (c.moveToNext()) {
                JSONObject row = new JSONObject();
                row.put("customer", c.getString(c.getColumnIndexOrThrow(COL_CUSTOMER)));
                row.put("item", c.getString(c.getColumnIndexOrThrow(COL_ITEM)));
                row.put("type", c.getString(c.getColumnIndexOrThrow(COL_TYPE)));
                row.put("amount", c.getDouble(c.getColumnIndexOrThrow(COL_AMOUNT)));
                row.put("date", c.getString(c.getColumnIndexOrThrow(COL_DATE)));
                entries.put(row);
            }
        }
        root.put("backup_type", "KHATA_ONLY");
        root.put("format_version", 2);
        root.put("entries", entries);
        return root.toString(2);
    }

    public int restoreKhataOnlyJson(String jsonText, boolean replaceExisting)
            throws JSONException {
        JSONObject root = new JSONObject(jsonText);
        if (!"KHATA_ONLY".equals(root.optString("backup_type")))
            throw new IllegalArgumentException("Invalid backup type");
        JSONArray entries = root.getJSONArray("entries");
        SQLiteDatabase db = getWritableDatabase();
        int restored = 0;
        db.beginTransaction();
        try {
            if (replaceExisting) db.delete(TABLE_KHATA, null, null);
            for (int i = 0; i < entries.length(); i++) {
                JSONObject row = entries.getJSONObject(i);
                String customer = row.getString("customer").trim();
                String item = row.getString("item").trim();
                String type = row.optString("type", "UDHAAR");
                double amount = row.getDouble("amount");
                String date = row.getString("date");
                if (customer.isEmpty() || item.isEmpty() || amount < 0 ||
                        !Double.isFinite(amount)) throw new JSONException("Invalid entry");
                ContentValues v = new ContentValues();
                v.put(COL_CUSTOMER, customer);
                v.put(COL_ITEM, item);
                v.put(COL_TYPE, "JAMA".equals(type) ? "JAMA" : "UDHAAR");
                v.put(COL_AMOUNT, amount);
                v.put(COL_DATE, date);
                if (db.insertOrThrow(TABLE_KHATA, null, v) > 0) restored++;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return restored;
    }

    private String money(double value) {
        return String.format(Locale.getDefault(), "%.2f", value);
    }
}
