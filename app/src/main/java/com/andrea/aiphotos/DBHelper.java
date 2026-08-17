package com.andrea.aiphotos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.andrea.aiphotos.model.User;

import org.mindrot.jbcrypt.BCrypt;


public class DBHelper  extends SQLiteOpenHelper {

    public static final String DBNAME = "AIPhotos.db";
    private static final String TAG = "SQLITE_UPDATE";

    public DBHelper(@Nullable Context context) {
        super(context, DBNAME, null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase myDB) {
        myDB.execSQL("create Table users(id INTEGER PRIMARY KEY AUTOINCREMENT, email TEXT UNIQUE, passHash TEXT)");

        String createOTPTable = "CREATE TABLE password_resets (" +
                "id INTEGER PRIMARY KEY, " +
                "email TEXT, " +
                "otp_code TEXT, " +
                "timestamp INTEGER);";
        myDB.execSQL(createOTPTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase myDB, int oldVersion, int newVersion) {
        myDB.execSQL("drop Table if exists users");
        myDB.execSQL("drop Table if exists password_resets");
        onCreate(myDB);
    }

    public Boolean insertData(User user) {
        SQLiteDatabase myDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("email", user.getEmail());
        String passHash = BCrypt.hashpw(user.getPass(), BCrypt.gensalt());
        contentValues.put("passHash", passHash);
        long result = myDB.insert("users", null, contentValues);
        myDB.close();
        return result != 0;
    }

    public Boolean checkEmailPassword(User user) {
        SQLiteDatabase myDB = this.getReadableDatabase();
        Cursor cursor = myDB.rawQuery("Select passHash from users where email = ?", new String[]{user.getEmail()});
        if (cursor.moveToFirst()) {
            String storedHash = cursor.getString(0);
            cursor.close();
            try {
                return BCrypt.checkpw(user.getPass(), storedHash);
            } catch (Exception e) {
                return false;
            }
        }
        cursor.close();
        myDB.close();
        return false;
    }

    public Boolean checkEmail(String email){
        SQLiteDatabase myDB = this.getReadableDatabase();
        Cursor cursor = myDB.rawQuery("SELECT email FROM users WHERE email = ?", new String[]{email});
        if(cursor.moveToFirst()){
            cursor.close();
            return true;
        }
        cursor.close();
        myDB.close();
        return false;
    }

    public Boolean updatePassword(String email, String newPassword) {
        SQLiteDatabase myDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        String passHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        contentValues.put("passHash", passHash);
        try {
            Log.d(TAG, "Tentativo di update per email: " + email + " con nuova PW: " + newPassword);

            int result = myDB.update("users", contentValues, "email = ?", new String[]{email});
            Log.d(TAG, "Query eseguita. Righe modificate: " + result);

            // Se restituisce 0, significa che l'email passata non esiste nella tabella!
            if (result == 0) {
                Log.w(TAG, "ATTENZIONE: L'update ha restituito 0. L'email '" + email + "' esiste nel DB?");
            }
            myDB.close();
            return result > 0;
        } catch (Exception e) {
            Log.w(TAG, "Errore durante l'update della password: " + e.getMessage());
            myDB.close();
            return false;
        }
    }

    public Boolean insertOtp(OtpCode code){
        SQLiteDatabase myDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("email", code.getEmail());
        contentValues.put("otp_code", code.getCode());
        contentValues.put("timestamp", code.getTimestamp());
        long result = myDB.insert("password_resets", null, contentValues);
        myDB.close();
        return result != 0;
    }
}
