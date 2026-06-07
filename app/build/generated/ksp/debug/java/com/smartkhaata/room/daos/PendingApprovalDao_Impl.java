package com.smartkhaata.room.daos;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.smartkhaata.room.entities.PendingApprovalEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class PendingApprovalDao_Impl implements PendingApprovalDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<PendingApprovalEntity> __insertionAdapterOfPendingApprovalEntity;

  private final EntityDeletionOrUpdateAdapter<PendingApprovalEntity> __deletionAdapterOfPendingApprovalEntity;

  private final EntityDeletionOrUpdateAdapter<PendingApprovalEntity> __updateAdapterOfPendingApprovalEntity;

  public PendingApprovalDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPendingApprovalEntity = new EntityInsertionAdapter<PendingApprovalEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `pending_approvals` (`id`,`type`,`itemName`,`description`,`itemDataJson`,`requestedByWorkerId`,`requestedByWorkerName`,`requestDateMillis`,`status`) VALUES (?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PendingApprovalEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getType());
        statement.bindString(3, entity.getItemName());
        statement.bindString(4, entity.getDescription());
        statement.bindString(5, entity.getItemDataJson());
        statement.bindString(6, entity.getRequestedByWorkerId());
        statement.bindString(7, entity.getRequestedByWorkerName());
        statement.bindLong(8, entity.getRequestDateMillis());
        statement.bindString(9, entity.getStatus());
      }
    };
    this.__deletionAdapterOfPendingApprovalEntity = new EntityDeletionOrUpdateAdapter<PendingApprovalEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `pending_approvals` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PendingApprovalEntity entity) {
        statement.bindString(1, entity.getId());
      }
    };
    this.__updateAdapterOfPendingApprovalEntity = new EntityDeletionOrUpdateAdapter<PendingApprovalEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `pending_approvals` SET `id` = ?,`type` = ?,`itemName` = ?,`description` = ?,`itemDataJson` = ?,`requestedByWorkerId` = ?,`requestedByWorkerName` = ?,`requestDateMillis` = ?,`status` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PendingApprovalEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getType());
        statement.bindString(3, entity.getItemName());
        statement.bindString(4, entity.getDescription());
        statement.bindString(5, entity.getItemDataJson());
        statement.bindString(6, entity.getRequestedByWorkerId());
        statement.bindString(7, entity.getRequestedByWorkerName());
        statement.bindLong(8, entity.getRequestDateMillis());
        statement.bindString(9, entity.getStatus());
        statement.bindString(10, entity.getId());
      }
    };
  }

  @Override
  public Object insertApproval(final PendingApprovalEntity approval,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfPendingApprovalEntity.insert(approval);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteApproval(final PendingApprovalEntity approval,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfPendingApprovalEntity.handle(approval);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateApproval(final PendingApprovalEntity approval,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfPendingApprovalEntity.handle(approval);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<PendingApprovalEntity>> getAllPendingApprovalsFlow() {
    final String _sql = "SELECT * FROM pending_approvals WHERE status = 'pending' ORDER BY requestDateMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"pending_approvals"}, new Callable<List<PendingApprovalEntity>>() {
      @Override
      @NonNull
      public List<PendingApprovalEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfItemName = CursorUtil.getColumnIndexOrThrow(_cursor, "itemName");
          final int _cursorIndexOfDescription = CursorUtil.getColumnIndexOrThrow(_cursor, "description");
          final int _cursorIndexOfItemDataJson = CursorUtil.getColumnIndexOrThrow(_cursor, "itemDataJson");
          final int _cursorIndexOfRequestedByWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerId");
          final int _cursorIndexOfRequestedByWorkerName = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerName");
          final int _cursorIndexOfRequestDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "requestDateMillis");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final List<PendingApprovalEntity> _result = new ArrayList<PendingApprovalEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PendingApprovalEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpType;
            _tmpType = _cursor.getString(_cursorIndexOfType);
            final String _tmpItemName;
            _tmpItemName = _cursor.getString(_cursorIndexOfItemName);
            final String _tmpDescription;
            _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
            final String _tmpItemDataJson;
            _tmpItemDataJson = _cursor.getString(_cursorIndexOfItemDataJson);
            final String _tmpRequestedByWorkerId;
            _tmpRequestedByWorkerId = _cursor.getString(_cursorIndexOfRequestedByWorkerId);
            final String _tmpRequestedByWorkerName;
            _tmpRequestedByWorkerName = _cursor.getString(_cursorIndexOfRequestedByWorkerName);
            final long _tmpRequestDateMillis;
            _tmpRequestDateMillis = _cursor.getLong(_cursorIndexOfRequestDateMillis);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            _item = new PendingApprovalEntity(_tmpId,_tmpType,_tmpItemName,_tmpDescription,_tmpItemDataJson,_tmpRequestedByWorkerId,_tmpRequestedByWorkerName,_tmpRequestDateMillis,_tmpStatus);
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
  public Object getAllPendingApprovalsOnce(
      final Continuation<? super List<PendingApprovalEntity>> $completion) {
    final String _sql = "SELECT * FROM pending_approvals WHERE status = 'pending'";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PendingApprovalEntity>>() {
      @Override
      @NonNull
      public List<PendingApprovalEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfItemName = CursorUtil.getColumnIndexOrThrow(_cursor, "itemName");
          final int _cursorIndexOfDescription = CursorUtil.getColumnIndexOrThrow(_cursor, "description");
          final int _cursorIndexOfItemDataJson = CursorUtil.getColumnIndexOrThrow(_cursor, "itemDataJson");
          final int _cursorIndexOfRequestedByWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerId");
          final int _cursorIndexOfRequestedByWorkerName = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerName");
          final int _cursorIndexOfRequestDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "requestDateMillis");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final List<PendingApprovalEntity> _result = new ArrayList<PendingApprovalEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PendingApprovalEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpType;
            _tmpType = _cursor.getString(_cursorIndexOfType);
            final String _tmpItemName;
            _tmpItemName = _cursor.getString(_cursorIndexOfItemName);
            final String _tmpDescription;
            _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
            final String _tmpItemDataJson;
            _tmpItemDataJson = _cursor.getString(_cursorIndexOfItemDataJson);
            final String _tmpRequestedByWorkerId;
            _tmpRequestedByWorkerId = _cursor.getString(_cursorIndexOfRequestedByWorkerId);
            final String _tmpRequestedByWorkerName;
            _tmpRequestedByWorkerName = _cursor.getString(_cursorIndexOfRequestedByWorkerName);
            final long _tmpRequestDateMillis;
            _tmpRequestDateMillis = _cursor.getLong(_cursorIndexOfRequestDateMillis);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            _item = new PendingApprovalEntity(_tmpId,_tmpType,_tmpItemName,_tmpDescription,_tmpItemDataJson,_tmpRequestedByWorkerId,_tmpRequestedByWorkerName,_tmpRequestDateMillis,_tmpStatus);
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
  public Object getApprovalById(final String id,
      final Continuation<? super PendingApprovalEntity> $completion) {
    final String _sql = "SELECT * FROM pending_approvals WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<PendingApprovalEntity>() {
      @Override
      @Nullable
      public PendingApprovalEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfItemName = CursorUtil.getColumnIndexOrThrow(_cursor, "itemName");
          final int _cursorIndexOfDescription = CursorUtil.getColumnIndexOrThrow(_cursor, "description");
          final int _cursorIndexOfItemDataJson = CursorUtil.getColumnIndexOrThrow(_cursor, "itemDataJson");
          final int _cursorIndexOfRequestedByWorkerId = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerId");
          final int _cursorIndexOfRequestedByWorkerName = CursorUtil.getColumnIndexOrThrow(_cursor, "requestedByWorkerName");
          final int _cursorIndexOfRequestDateMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "requestDateMillis");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final PendingApprovalEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpType;
            _tmpType = _cursor.getString(_cursorIndexOfType);
            final String _tmpItemName;
            _tmpItemName = _cursor.getString(_cursorIndexOfItemName);
            final String _tmpDescription;
            _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
            final String _tmpItemDataJson;
            _tmpItemDataJson = _cursor.getString(_cursorIndexOfItemDataJson);
            final String _tmpRequestedByWorkerId;
            _tmpRequestedByWorkerId = _cursor.getString(_cursorIndexOfRequestedByWorkerId);
            final String _tmpRequestedByWorkerName;
            _tmpRequestedByWorkerName = _cursor.getString(_cursorIndexOfRequestedByWorkerName);
            final long _tmpRequestDateMillis;
            _tmpRequestDateMillis = _cursor.getLong(_cursorIndexOfRequestDateMillis);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            _result = new PendingApprovalEntity(_tmpId,_tmpType,_tmpItemName,_tmpDescription,_tmpItemDataJson,_tmpRequestedByWorkerId,_tmpRequestedByWorkerName,_tmpRequestDateMillis,_tmpStatus);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
