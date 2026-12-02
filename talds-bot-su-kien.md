# TALDS bot — sự kiện và chỗ bấm

Nguồn: app `com.assist.touchcore` 1.1.0 đang chạy trên Vivo `V2324A`, cộng với mã đã giải nén của APK.

Script luật trận (`scriptBin` / `configBin` / `swapBin`) và bộ ảnh mẫu nằm trong thư mục riêng của app:

- `/data/user/0/com.assist.touchcore/files/cloud_templates`
- `/data/user/0/com.assist.touchcore/files/logs/talds_bot.log`

Bản đang cài không bật debuggable, bộ nhớ dùng chung của máy không có bản sao. adb không đọc được hai đường dẫn trên, nên bảng dưới là danh mục gắn trong app: tên mẫu nào thì chạm vùng nào, và luồng nào tự chạy khi thấy mẫu đó. Bảng luật chi tiết tải từ máy chủ (rule id, điều kiện bóng, chuỗi hành động) không có trong file này.

## Tên mẫu → vùng chạm

Khi ảnh mẫu khớp, app lấy tên file (không đuôi) rồi chọn vùng. Ưu tiên map tên; không có thì rơi vào nhóm dưới.

| Tên mẫu | Khi khớp thì chạm |
|---|---|
| `doihinh` | TOP_CENTER |
| `dteam` | BOTTOM_CENTER |
| `boot`, `thaynguoi`, `xqc`, `b4tick`, `bxdo`, `clear` | TOP_RIGHT |
| `fplay`, `b2continiu`, `continue`, `tieptuc`, `cresum` | BOTTOM_RIGHT |
| `gback`, `zzhome`, `bcareer` | TOP_LEFT |
| `skip`, `next`, `ballvaogame`, `timcauthu` | BOTTOM_CENTER |
| `bok`, `a1tick`, `discard`, `aclaim`, `break`, `reload`, `retry`, `later`, `concede`, `xno`, `ano`, `bx no`, `continiuxanh`, `claimreward`, `acadeny`, `advison`, `ancelsan`, `dongungdung`, `dls`, `xtaikhoan` | CENTER |
| `vaogame` và khung lớn (rộng ≥ 840 hoặc cao ≥ 440, tùy nhánh) | FULL_SCREEN |
| Tên khác, có khung | Theo tâm khung (joystick, nút A/B/C/S, hoặc một trong các vùng trên) |
| Tên khác, không có khung | CENTER |

Nút trận tương ứng vùng: `JOYSTICK`, `BTN_A`, `BTN_B`, `BTN_C`, `BTN_S`.

## Luồng menu (não bot, khi không ở trong trận)

| Thấy | Việc kích hoạt |
|---|---|
| `clear` | Bấm clear, trạng thái `WAIT_AFTER_CLEAR`. Hết giờ mà không thấy `vaogame` thì bỏ chờ |
| Màn home và auto quảng cáo bật | `WAIT_BEFORE_AD_CLICK` → xem QC (`WAIT_AD_WATCH_15S`) → `LOOP_AD_EXIT_BACK` bấm mẫu đóng QC. Hết giờ thì bấm Back rồi tìm tiếp tục |
| `b2continiu`, `continue`, `tieptuc` | Bấm tiếp tục (BOTTOM_RIGHT) |
| `doihinh` | Bấm đội hình (TOP_CENTER). Rule id dạng `none_doihinh` |
| `btimcauthu` và quyền Tìm cầu thủ | Vào chuỗi scout bên dưới |
| Tên chứa `break` | Dừng bot và đóng `com.firsttouchgames.dls7` |
| Menu đứng quá `MenuAntiStuckMs` | Bấm Back |

## Tìm cầu thủ

Chỉ chạy khi ô Tìm cầu thủ được cấp quyền và người dùng đã nhập tên.

| Bước | Khi nào | Việc làm |
|---|---|---|
| `SCOUT_WAIT_AFTER_BTIM` | Vừa thấy `btimcauthu` | Chờ rồi OCR |
| `SCOUT_OCR_PASS_1` | Sau chờ | OCR danh sách. Khớp tên thì bấm cầu thủ |
| `SCOUT_WAIT_AFTER_SWIPE` | Lượt 1 không khớp | Vuốt danh sách |
| `SCOUT_OCR_PASS_2` | Sau vuốt | OCR lần 2 |
| `SCOUT_WAIT_AFTER_PLAYER` | Đã bấm đúng tên | Chờ màn mua |
| `SCOUT_FIND_BUY` | Thấy mẫu `buy` | Bấm mua. Hết giờ thì về menu thường |
| `SCOUT_FIND_GBACK` | Sau mua | Tìm `gback`. Hết giờ thì chuyển sang tìm `dteam` |
| `SCOUT_WAIT_AFTER_GBACK` | Đã bấm `gback` | Chờ |
| `SCOUT_FIND_DTEAM` | Thấy `dteam` | Bấm rồi trả menu thường. Hết giờ cũng trả menu thường |

## Trong trận

Trạng thái mắt: `ATTACK`, `DEFENSE`, `NONE`. Tình huống cố định: `CORNER`, `FREEKICK`, `PENALTY`.

| Tình huống | Việc làm gắn trong code |
|---|---|
| Phạt góc | Đá A, tạt B, dứt điểm A, rồi hoàn thành |
| Đá phạt | Nhắm joystick, sút A |
| Phạt đền | Nhắm joystick, sút B |
| Đọc biên | Kéo biên trái hoặc phải, có nhịp bấm S |
| Rule script (TBIN1) | Khớp điều kiện rồi chạy chuỗi hành động. Nội dung từng rule nằm ở payload máy chủ, không đọc được từ máy |

Hành động một rule có thể chứa: Press/Hold nút A B C S, nhả nút, nhả tất cả, kéo joystick (hướng cố định, theo phía bóng, hoặc ngẫu nhiên), AutoClick mẫu `menu` hoặc `khancap`, Back, Wait, Cooldown, LockAttack.

Điều kiện một rule có thể là: trạng thái ATTACK/DEFENSE/NONE, loại tình huống, bóng của mình, bị cướp bóng, thấy bóng, khoảng cách, vùng bóng, vùng biên, tên menu (`contains` / `equals` / một trong nhiều tên), chuỗi khẩn cấp.

## Đổi thẻ

Não riêng. Không chạy cùng script trận.

| Khi | Việc làm |
|---|---|
| Ảnh mẫu thẻ khớp trên ngưỡng | AutoClick đúng mẫu |
| Đếm FIT hoặc TEC tăng | `IncCounter` |
| Đủ mục tiêu FIT, TEC hoặc số lượt | Dừng, dòng trạng thái “Hoàn thành mục tiêu” |
| Đội hình đầy | `SquadFullRedirect` (có thể bấm Back trước) |
| Chờ giữa các bước | `Wait` |

Ngưỡng người dùng chỉnh trên màn chính: mục tiêu FIT, mục tiêu TEC, mua/lượt, khớp số %.
