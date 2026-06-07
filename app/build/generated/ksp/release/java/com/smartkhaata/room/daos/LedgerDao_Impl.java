package com.smartkhaata.room.daos;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.ArrayMap;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.smartkhaata.room.entities.LedgerEntryEntity;
import com.smartkhaata.room.entities.LedgerItemEntity;
import com.smartkhaata.room.relations.LedgerEntryWithItems;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class LedgerDao_Impl implements LedgerDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<LedgerEntryEntity> __insertionAdapterOfLedgerEntryEntity;

  private final EntityInsertionAdapter<LedgerItemEntity> __insertionAdapterOfLedgerItemEntity;

  private final EntityDeletionOrUpdateAdapter<LedgerEntryEntity> __deletionAdapterOfLedgerEntryEntity;

  private final SharedSQLiteStatement __preparedStmtOfMarkAsSettled;

  private final SharedSQLiteStatement __preparedStmtOfUpdatePaymentProgress;

  public LedgerDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfLedgerEntryEntity = new EntityInsertionAdapter<LedgerEntryEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `ledger_entries` (`id`,`ownerType`,`ownerId`,`ownerName`,`entryType`,`amount`,`paidAmount`,`note`,`dateMillis`,`deadline`,`status`,`isManualAmount`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final LedgerEntryEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getOwnerType());
        statement.bindString(3, entity.getOwnerId());
        statement.bindString(4, entity.getOwnerName());
        statement.bindString(5, entity.getEntryType());
        statement.bindDouble(6, entity.getAmount());
        statement.bindDouble(7, entity.getPaidAmount());
        statement.bindString(8, entity.getNote());
        statement.bindLong(9, entity.getDateMillis());
        statement.bindLong(10, entity.getDeadline());
        statement.bindString(11, entity.getStatus());
        final int _tmp = entity.isManualAmount() ? 1 : 0;
        statement.bindLong(12, _tmp);
      }
    };
    this.__insertionAdapterOfLedgerItemEntity = new EntityInsertionAdapter<LedgerItemEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `ledger_items` (`id`,`ledgerEntryId`,`productId`,`productName`,`pricePerUnit`,`quantity`,`unit`) VALUES (?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final LedgerItemEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getLedgerEntryId());
        statement.bindString(3, entity.getProductId());
        statement.bindString(4, entity.getProductName());
        statement.bindDouble(5, entity.getPricePerUnit());
        statement.bindDouble(6, entity.getQuantity());
        statement.bindString(7, entity.getUnit());
      }
    };
    this.__deletionAdapterOfLedgerEntryEntity = new EntityDeletionOrUpdateAdapter<LedgerEntryEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `ledger_entries` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final LedgerEntryEntity entity) {
        statement.bindString(1, entity.getId());
      }
    };
    this.__preparedStmtOfMarkAsSettled = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ledger_entries SET status = 'settled' WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdatePaymentProgress = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ledger_entries SET paidAmount = ?, status = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertEntry(final LedgerEntryEntity entry,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfLedgerEntryEntity.insert(entry);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertItems(final List<LedgerItemEntity> items,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfLedgerItemEntity.insert(items);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteEntry(final LedgerEntryEntity entry,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfLedgerEntryEntity.handle(entry);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object markAsSettled(final String entryId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkAsSettled.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, entryId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkAsSettled.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updatePaymentProgress(final String entryId, final double paidAmount,
      final String status, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdatePaymentProgress.acquire();
        int _argIndex = 1;
        _stmt.bindDouble(_argIndex, paidAmount);
        _argIndex = 2;
        _stmt.bindString(_argIndex, status);
        _argIndex = 3;
        _stmt.bindString(_argIndex, entryId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdatePaymentProgress.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<LedgerEntryEntity>> getEntriesFor(final String ownerType, final String ownerId) {
    final String _sql = "\n"
            + "        SELECT * FROM ledger_entries \n"
            + "        WHERE ownerType = ? AND ownerId = ? \n"
            + "        ORDER BY dateMillis DESC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, ownerType);
    _argIndex = 2;
    _statement.bindString(_argIndex, ownerId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ledger_entries"}, new Callable<List<LedgerEntryEntity>>() {
      @Override
      @NonNull
      public List<LedgerEntryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
          final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
          final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
          final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
          final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
          final List<LedgerEntryEntity> _result = new ArrayList<LedgerEntryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LedgerEntryEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpOwnerType;
            _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
            final String _tmpOwnerId;
            _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
            final String _tmpOwnerName;
            _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
            final String _tmpEntryType;
            _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final double _tmpPaidAmount;
            _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpDateMillis;
            _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
            final long _tmpDeadline;
            _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final boolean _tmpIsManualAmount;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
            _tmpIsManualAmount = _tmp != 0;
            _item = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<LedgerEntryWithItems>> getEntriesWithItemsFor(final String ownerType,
      final String ownerId) {
    final String _sql = "\n"
            + "        SELECT * FROM ledger_entries \n"
            + "        WHERE ownerType = ? AND ownerId = ? \n"
            + "        ORDER BY dateMillis DESC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, ownerType);
    _argIndex = 2;
    _statement.bindString(_argIndex, ownerId);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"ledger_items",
        "ledger_entries"}, new Callable<List<LedgerEntryWithItems>>() {
      @Override
      @NonNull
      public List<LedgerEntryWithItems> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
            final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
            final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
            final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
            final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
            final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
            final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
            final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
            final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
            final ArrayMap<String, ArrayList<LedgerItemEntity>> _collectionItems = new ArrayMap<String, ArrayList<LedgerItemEntity>>();
            while (_cursor.moveToNext()) {
              final String _tmpKey;
              _tmpKey = _cursor.getString(_cursorIndexOfId);
              if (!_collectionItems.containsKey(_tmpKey)) {
                _collectionItems.put(_tmpKey, new ArrayList<LedgerItemEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipledgerItemsAscomSmartkhaataRoomEntitiesLedgerItemEntity(_collectionItems);
            final List<LedgerEntryWithItems> _result = new ArrayList<LedgerEntryWithItems>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final LedgerEntryWithItems _item;
              final LedgerEntryEntity _tmpEntry;
              final String _tmpId;
              _tmpId = _cursor.getString(_cursorIndexOfId);
              final String _tmpOwnerType;
              _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
              final String _tmpOwnerId;
              _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
              final String _tmpOwnerName;
              _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
              final String _tmpEntryType;
              _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
              final double _tmpAmount;
              _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
              final double _tmpPaidAmount;
              _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
              final String _tmpNote;
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
              final long _tmpDateMillis;
              _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
              final long _tmpDeadline;
              _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
              final String _tmpStatus;
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
              final boolean _tmpIsManualAmount;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
              _tmpIsManualAmount = _tmp != 0;
              _tmpEntry = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
              final ArrayList<LedgerItemEntity> _tmpItemsCollection;
              final String _tmpKey_1;
              _tmpKey_1 = _cursor.getString(_cursorIndexOfId);
              _tmpItemsCollection = _collectionItems.get(_tmpKey_1);
              _item = new LedgerEntryWithItems(_tmpEntry,_tmpItemsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<LedgerEntryEntity>> getPendingBorrowsWithDeadlines() {
    final String _sql = "\n"
            + "        SELECT * FROM ledger_entries \n"
            + "        WHERE entryType = 'borrow' AND status = 'pending' AND deadline > 0\n"
            + "        ORDER BY deadline ASC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ledger_entries"}, new Callable<List<LedgerEntryEntity>>() {
      @Override
      @NonNull
      public List<LedgerEntryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
          final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
          final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
          final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
          final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
          final List<LedgerEntryEntity> _result = new ArrayList<LedgerEntryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LedgerEntryEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpOwnerType;
            _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
            final String _tmpOwnerId;
            _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
            final String _tmpOwnerName;
            _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
            final String _tmpEntryType;
            _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final double _tmpPaidAmount;
            _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpDateMillis;
            _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
            final long _tmpDeadline;
            _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final boolean _tmpIsManualAmount;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
            _tmpIsManualAmount = _tmp != 0;
            _item = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getEntryByIdOnce(final String id,
      final Continuation<? super LedgerEntryEntity> $completion) {
    final String _sql = "SELECT * FROM ledger_entries WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<LedgerEntryEntity>() {
      @Override
      @Nullable
      public LedgerEntryEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
          final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
          final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
          final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
          final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
          final LedgerEntryEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpOwnerType;
            _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
            final String _tmpOwnerId;
            _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
            final String _tmpOwnerName;
            _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
            final String _tmpEntryType;
            _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final double _tmpPaidAmount;
            _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpDateMillis;
            _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
            final long _tmpDeadline;
            _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final boolean _tmpIsManualAmount;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
            _tmpIsManualAmount = _tmp != 0;
            _result = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getItemsForEntry(final String entryId,
      final Continuation<? super List<LedgerItemEntity>> $completion) {
    final String _sql = "SELECT * FROM ledger_items WHERE ledgerEntryId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, entryId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LedgerItemEntity>>() {
      @Override
      @NonNull
      public List<LedgerItemEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfLedgerEntryId = CursorUtil.getColumnIndexOrThrow(_cursor, "ledgerEntryId");
          final int _cursorIndexOfProductId = CursorUtil.getColumnIndexOrThrow(_cursor, "productId");
          final int _cursorIndexOfProductName = CursorUtil.getColumnIndexOrThrow(_cursor, "productName");
          final int _cursorIndexOfPricePerUnit = CursorUtil.getColumnIndexOrThrow(_cursor, "pricePerUnit");
          final int _cursorIndexOfQuantity = CursorUtil.getColumnIndexOrThrow(_cursor, "quantity");
          final int _cursorIndexOfUnit = CursorUtil.getColumnIndexOrThrow(_cursor, "unit");
          final List<LedgerItemEntity> _result = new ArrayList<LedgerItemEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LedgerItemEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpLedgerEntryId;
            _tmpLedgerEntryId = _cursor.getString(_cursorIndexOfLedgerEntryId);
            final String _tmpProductId;
            _tmpProductId = _cursor.getString(_cursorIndexOfProductId);
            final String _tmpProductName;
            _tmpProductName = _cursor.getString(_cursorIndexOfProductName);
            final double _tmpPricePerUnit;
            _tmpPricePerUnit = _cursor.getDouble(_cursorIndexOfPricePerUnit);
            final double _tmpQuantity;
            _tmpQuantity = _cursor.getDouble(_cursorIndexOfQuantity);
            final String _tmpUnit;
            _tmpUnit = _cursor.getString(_cursorIndexOfUnit);
            _item = new LedgerItemEntity(_tmpId,_tmpLedgerEntryId,_tmpProductId,_tmpProductName,_tmpPricePerUnit,_tmpQuantity,_tmpUnit);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<LedgerEntryWithItems>> getAllEntriesWithItems() {
    final String _sql = "SELECT * FROM ledger_entries ORDER BY dateMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"ledger_items",
        "ledger_entries"}, new Callable<List<LedgerEntryWithItems>>() {
      @Override
      @NonNull
      public List<LedgerEntryWithItems> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
            final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
            final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
            final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
            final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
            final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
            final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
            final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
            final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
            final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
            final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
            final ArrayMap<String, ArrayList<LedgerItemEntity>> _collectionItems = new ArrayMap<String, ArrayList<LedgerItemEntity>>();
            while (_cursor.moveToNext()) {
              final String _tmpKey;
              _tmpKey = _cursor.getString(_cursorIndexOfId);
              if (!_collectionItems.containsKey(_tmpKey)) {
                _collectionItems.put(_tmpKey, new ArrayList<LedgerItemEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipledgerItemsAscomSmartkhaataRoomEntitiesLedgerItemEntity(_collectionItems);
            final List<LedgerEntryWithItems> _result = new ArrayList<LedgerEntryWithItems>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final LedgerEntryWithItems _item;
              final LedgerEntryEntity _tmpEntry;
              final String _tmpId;
              _tmpId = _cursor.getString(_cursorIndexOfId);
              final String _tmpOwnerType;
              _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
              final String _tmpOwnerId;
              _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
              final String _tmpOwnerName;
              _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
              final String _tmpEntryType;
              _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
              final double _tmpAmount;
              _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
              final double _tmpPaidAmount;
              _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
              final String _tmpNote;
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
              final long _tmpDateMillis;
              _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
              final long _tmpDeadline;
              _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
              final String _tmpStatus;
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
              final boolean _tmpIsManualAmount;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
              _tmpIsManualAmount = _tmp != 0;
              _tmpEntry = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
              final ArrayList<LedgerItemEntity> _tmpItemsCollection;
              final String _tmpKey_1;
              _tmpKey_1 = _cursor.getString(_cursorIndexOfId);
              _tmpItemsCollection = _collectionItems.get(_tmpKey_1);
              _item = new LedgerEntryWithItems(_tmpEntry,_tmpItemsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getPendingBorrowsWithDeadlinesList(
      final Continuation<? super List<LedgerEntryEntity>> $completion) {
    final String _sql = "\n"
            + "        SELECT * FROM ledger_entries \n"
            + "        WHERE entryType = 'borrow' AND status = 'pending' AND deadline > 0\n"
            + "        ORDER BY deadline ASC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LedgerEntryEntity>>() {
      @Override
      @NonNull
      public List<LedgerEntryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
          final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
          final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
          final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
          final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
          final List<LedgerEntryEntity> _result = new ArrayList<LedgerEntryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LedgerEntryEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpOwnerType;
            _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
            final String _tmpOwnerId;
            _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
            final String _tmpOwnerName;
            _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
            final String _tmpEntryType;
            _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final double _tmpPaidAmount;
            _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpDateMillis;
            _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
            final long _tmpDeadline;
            _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final boolean _tmpIsManualAmount;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
            _tmpIsManualAmount = _tmp != 0;
            _item = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllEntriesOnce(final Continuation<? super List<LedgerEntryEntity>> $completion) {
    final String _sql = "SELECT * FROM ledger_entries ORDER BY dateMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<LedgerEntryEntity>>() {
      @Override
      @NonNull
      public List<LedgerEntryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfOwnerType = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerType");
          final int _cursorIndexOfOwnerId = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerId");
          final int _cursorIndexOfOwnerName = CursorUtil.getColumnIndexOrThrow(_cursor, "ownerName");
          final int _cursorIndexOfEntryType = CursorUtil.getColumnIndexOrThrow(_cursor, "entryType");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfPaidAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "paidAmount");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "dateMillis");
          final int _cursorIndexOfDeadline = CursorUtil.getColumnIndexOrThrow(_cursor, "deadline");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfIsManualAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "isManualAmount");
          final List<LedgerEntryEntity> _result = new ArrayList<LedgerEntryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final LedgerEntryEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpOwnerType;
            _tmpOwnerType = _cursor.getString(_cursorIndexOfOwnerType);
            final String _tmpOwnerId;
            _tmpOwnerId = _cursor.getString(_cursorIndexOfOwnerId);
            final String _tmpOwnerName;
            _tmpOwnerName = _cursor.getString(_cursorIndexOfOwnerName);
            final String _tmpEntryType;
            _tmpEntryType = _cursor.getString(_cursorIndexOfEntryType);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final double _tmpPaidAmount;
            _tmpPaidAmount = _cursor.getDouble(_cursorIndexOfPaidAmount);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpDateMillis;
            _tmpDateMillis = _cursor.getLong(_cursorIndexOfDateMillis);
            final long _tmpDeadline;
            _tmpDeadline = _cursor.getLong(_cursorIndexOfDeadline);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final boolean _tmpIsManualAmount;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsManualAmount);
            _tmpIsManualAmount = _tmp != 0;
            _item = new LedgerEntryEntity(_tmpId,_tmpOwnerType,_tmpOwnerId,_tmpOwnerName,_tmpEntryType,_tmpAmount,_tmpPaidAmount,_tmpNote,_tmpDateMillis,_tmpDeadline,_tmpStatus,_tmpIsManualAmount);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getTotalReceivable(final Continuation<? super Double> $completion) {
    final String _sql = "\n"
            + "        SELECT COALESCE(SUM(balance), 0.0) FROM (\n"
            + "            SELECT COALESCE(SUM(CASE WHEN entryType = 'borrow' THEN amount ELSE 0 END), 0) -\n"
            + "                   COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0) AS balance\n"
            + "            FROM ledger_entries\n"
            + "            WHERE ownerType = 'customer'\n"
            + "            GROUP BY ownerId\n"
            + "        ) WHERE balance > 0\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Double>() {
      @Override
      @NonNull
      public Double call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Double _result;
          if (_cursor.moveToFirst()) {
            final double _tmp;
            _tmp = _cursor.getDouble(0);
            _result = _tmp;
          } else {
            _result = 0.0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getTotalPayable(final Continuation<? super Double> $completion) {
    final String _sql = "\n"
            + "        SELECT COALESCE(SUM(balance), 0.0) FROM (\n"
            + "            SELECT COALESCE(SUM(CASE WHEN entryType = 'borrow' THEN amount ELSE 0 END), 0) -\n"
            + "                   COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0) AS balance\n"
            + "            FROM ledger_entries\n"
            + "            WHERE ownerType = 'supplier'\n"
            + "            GROUP BY ownerId\n"
            + "        ) WHERE balance > 0\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Double>() {
      @Override
      @NonNull
      public Double call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Double _result;
          if (_cursor.moveToFirst()) {
            final double _tmp;
            _tmp = _cursor.getDouble(0);
            _result = _tmp;
          } else {
            _result = 0.0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipledgerItemsAscomSmartkhaataRoomEntitiesLedgerItemEntity(
      @NonNull final ArrayMap<String, ArrayList<LedgerItemEntity>> _map) {
    final Set<String> __mapKeySet = _map.keySet();
    if (__mapKeySet.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchArrayMap(_map, true, (map) -> {
        __fetchRelationshipledgerItemsAscomSmartkhaataRoomEntitiesLedgerItemEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `id`,`ledgerEntryId`,`productId`,`productName`,`pricePerUnit`,`quantity`,`unit` FROM `ledger_items` WHERE `ledgerEntryId` IN (");
    final int _inputSize = __mapKeySet.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _stmt = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (String _item : __mapKeySet) {
      _stmt.bindString(_argIndex, _item);
      _argIndex++;
    }
    final Cursor _cursor = DBUtil.query(__db, _stmt, false, null);
    try {
      final int _itemKeyIndex = CursorUtil.getColumnIndex(_cursor, "ledgerEntryId");
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfLedgerEntryId = 1;
      final int _cursorIndexOfProductId = 2;
      final int _cursorIndexOfProductName = 3;
      final int _cursorIndexOfPricePerUnit = 4;
      final int _cursorIndexOfQuantity = 5;
      final int _cursorIndexOfUnit = 6;
      while (_cursor.moveToNext()) {
        final String _tmpKey;
        _tmpKey = _cursor.getString(_itemKeyIndex);
        final ArrayList<LedgerItemEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final LedgerItemEntity _item_1;
          final String _tmpId;
          _tmpId = _cursor.getString(_cursorIndexOfId);
          final String _tmpLedgerEntryId;
          _tmpLedgerEntryId = _cursor.getString(_cursorIndexOfLedgerEntryId);
          final String _tmpProductId;
          _tmpProductId = _cursor.getString(_cursorIndexOfProductId);
          final String _tmpProductName;
          _tmpProductName = _cursor.getString(_cursorIndexOfProductName);
          final double _tmpPricePerUnit;
          _tmpPricePerUnit = _cursor.getDouble(_cursorIndexOfPricePerUnit);
          final double _tmpQuantity;
          _tmpQuantity = _cursor.getDouble(_cursorIndexOfQuantity);
          final String _tmpUnit;
          _tmpUnit = _cursor.getString(_cursorIndexOfUnit);
          _item_1 = new LedgerItemEntity(_tmpId,_tmpLedgerEntryId,_tmpProductId,_tmpProductName,_tmpPricePerUnit,_tmpQuantity,_tmpUnit);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
