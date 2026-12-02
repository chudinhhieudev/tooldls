package com.cdh.dlstool.tool

enum class GameArea {
    /** Menu ngoài trận, khi người chơi đang ở sảnh game. */
    OUTSIDE_MENU,

    /** Màn giới thiệu đội hình ngay sau khi vào trận. */
    MATCH_INTRO,

    /** Đang trong trận, có joystick và nút sút. */
    IN_MATCH,
}
