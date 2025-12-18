declare module 'react-native-sqlite-storage' {
    export interface SQLiteDatabase {
      transaction(
        callback: (tx: SQLiteTransaction) => void,
        error?: (err: any) => void,
        success?: () => void
      ): void;
  
      readTransaction(
        callback: (tx: SQLiteTransaction) => void,
        error?: (err: any) => void,
        success?: () => void
      ): void;
  
      close(): void;
    }
  
    export interface SQLiteTransaction {
      executeSql(
        sqlStatement: string,
        args?: any[],
        callback?: (tx: SQLiteTransaction, result: SQLiteResultSet) => void,
        error?: (tx: SQLiteTransaction, error: any) => boolean
      ): void;
    }
  
    export interface SQLiteResultSet {
      insertId?: number;
      rowsAffected?: number;
      rows: {
        length: number;
        item: (index: number) => any;
      };
    }
  
    export interface OpenDatabaseParams {
      name: string;
      location?: string;
    }
  
    const SQLite: {
      openDatabase(
        params: OpenDatabaseParams,
        success?: () => void,
        error?: (err: any) => void
      ): SQLiteDatabase;
  
      enablePromise(enable: boolean): void;
    };
  
    export default SQLite;
  }
  