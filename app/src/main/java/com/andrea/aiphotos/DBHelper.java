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

    public DBHelper(@Nullable Context context) {
        super(context, DBNAME, null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase MyDB) {
        MyDB.execSQL("create Table users(id INTEGER PRIMARY KEY AUTOINCREMENT, email TEXT UNIQUE, passHash TEXT)");

        String CREATE_OTP_TABLE = "CREATE TABLE password_resets (" +
                "id INTEGER PRIMARY KEY, " +
                "email TEXT, " + // Un solo codice attivo per email
                "otp_code TEXT, " +
                "timestamp INTEGER);"; // Salveremo il tempo in millisecondi
        MyDB.execSQL(CREATE_OTP_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase MyDB, int oldVersion, int newVersion) {
        MyDB.execSQL("drop Table if exists users");
        MyDB.execSQL("drop Table if exists password_resets");
        onCreate(MyDB);
    }

    public Boolean insertData(User user) {
        SQLiteDatabase MyDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("email", user.getEmail());
        String passHash = BCrypt.hashpw(user.getPass(), BCrypt.gensalt());
        contentValues.put("passHash", passHash);
        long result = MyDB.insert("users", null, contentValues);
        MyDB.close();
        return result != 0;
    }

    public Boolean checkEmailPassword(User user) {
        SQLiteDatabase MyDB = this.getReadableDatabase();
        Cursor cursor = MyDB.rawQuery("Select passHash from users where email = ?", new String[]{user.getEmail()});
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
        return false;
    }

    public Boolean checkEmail(String email){
        SQLiteDatabase MyDB = this.getReadableDatabase();
        Cursor cursor = MyDB.rawQuery("SELECT email FROM users WHERE email = ?", new String[]{email});
        if(cursor.moveToFirst()){
            cursor.close();
            return true;
        }
        cursor.close();
        return false;
    }

    public Boolean updatePassword(String email, String newPassword) {
        SQLiteDatabase MyDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        String passHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        contentValues.put("passHash", passHash);
        try {
            Log.d("SQLITE_UPDATE", "Tentativo di update per email: " + email + " con nuova PW: " + newPassword);

            // Eseguiamo l'update
            int result = MyDB.update("users", contentValues, "email = ?", new String[]{email});
            Log.d("SQLITE_UPDATE", "Query eseguita. Righe modificate: " + result);

            // Se restituisce 0, significa che l'email passata non esiste nella tabella!
            if (result == 0) {
                Log.w("SQLITE_UPDATE", "ATTENZIONE: L'update ha restituito 0. L'email '" + email + "' esiste nel DB?");
            }
            MyDB.close();
            return result > 0;
        } catch (Exception e) {
            Log.e("SQLITE_UPDATE", "Errore durante l'update della password: " + e.getMessage());
            e.printStackTrace();
            MyDB.close();
            return false;
        }
    }

    public Boolean insertOtp(OtpCode code){
        SQLiteDatabase MyDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("email", code.getEmail());
        contentValues.put("otp_code", code.getCode());
        contentValues.put("timestamp", code.getTimestamp());
        long result = MyDB.insert("password_resets", null, contentValues);
        MyDB.close();
        return result != 0;
    }
}
