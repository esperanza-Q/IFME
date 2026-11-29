package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 세계 한 개. 새 세계 만들기 화면(activity_create_world)에서 입력한 내용. */
@Entity(tableName = "worlds")
public class WorldEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";      // 세계 제목

    @NonNull
    public String choice1 = "";    // 선택지1

    @NonNull
    public String choice2 = "";    // 선택지2

    public int periodValue;        // 예상 기간 숫자

    @NonNull
    public String periodUnit = ""; // 예상 기간 단위 (일/주/개월/년)

    public long createdAt;         // 생성 시각 (System.currentTimeMillis)

    public boolean finished;       // 종료된 세계인지
}
