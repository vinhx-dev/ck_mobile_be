# E-Commerce Backend (Spring Boot)

Backend cho app Android `ecom_app`: tài khoản (đăng ký OTP email, JWT), danh mục, sản phẩm, giỏ hàng, đặt hàng, lịch sử mua hàng, routine cho AI và trang quản trị.

- [1. Chạy project](#1-chạy-project)
- [2. Cách hệ thống hoạt động](#2-cách-hệ-thống-hoạt-động)
- [3. Quy ước chung cho FE](#3-quy-ước-chung-cho-fe)
- [4. API xác thực](#4-api-xác-thực-auth)
- [5. API người dùng](#5-api-người-dùng-cần-đăng-nhập)
- [6. API admin](#6-api-admin-cần-role_admin)
- [7. Cấu trúc code](#7-cấu-trúc-code)

---

## 1. Chạy project

**Yêu cầu:** JDK 25, PostgreSQL (mặc định `localhost:5432`), Maven (hoặc `./mvnw` có sẵn).

Cách khuyên dùng: chạy cả hệ thống bằng Docker (xem `../README-docker.md`).

Mọi mật khẩu/key khai báo **duy nhất** trong `be/.env` (copy từ `be/.env.example`).
`application.properties` không chứa secret; khi chạy ngoài Docker từ thư mục `backend/`, Spring tự đọc `../.env`.

```bash
cd .. && docker compose up -d db && cd backend   # dùng Postgres của Docker (cổng 5433, DB_URL trong be/.env)
./maven                       # chạy app (script đã set JAVA_HOME), tương đương ./mvnw spring-boot:run
./maven compile               # kiểm tra biên dịch
./mvnw clean package          # build ra target/ecom-backend-0.0.1-SNAPSHOT.jar
```

Server: `http://localhost:8080/api` (Android emulator: `http://10.0.2.2:8080/api`).
Bảng trong DB được Hibernate tự tạo/cập nhật khi khởi động (`ddl-auto=update`).

**Biến môi trường** (khai báo trong `be/.env`)

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `PORT` | `8080` | Cổng server |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/mobile_ck` / `postgres` / **bắt buộc** | Kết nối DB |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | trống | Gmail + App Password 16 ký tự để gửi OTP. Để trống thì OTP chỉ in ra log |
| `JWT_SECRET` | **bắt buộc** | Tối thiểu 32 ký tự (`openssl rand -base64 48`) |
| `CLOUDINARY_CLOUD_NAME` / `CLOUDINARY_API_KEY` / `CLOUDINARY_API_SECRET` | trống | Tài khoản Cloudinary để lưu ảnh (lấy ở Cloudinary Dashboard). DB chỉ lưu link ảnh |

---

## 2. Cách hệ thống hoạt động

### 2.1. Tài khoản và phân quyền
- Đăng ký → tài khoản ở trạng thái `PENDING`, OTP 6 số gửi về email (hết hạn sau 5 phút, sai tối đa 5 lần).
- Xác thực OTP → `ACTIVE`, lúc này mới đăng nhập được.
- Đăng nhập trả về `accessToken` (JWT, 1 giờ) và `refreshToken` (30 ngày, dùng 1 lần).
- Có 2 quyền: `ROLE_USER` và `ROLE_ADMIN`. Quyền nằm trong access token.
- Admin khóa tài khoản (`BLOCKED`) → không đăng nhập/refresh được nữa; access token đang có hết hiệu lực sau tối đa 1 giờ.

| Nhóm API | Ai gọi được |
|---|---|
| `/auth/**` (trừ `/auth/me`) | Ai cũng gọi được |
| `GET /categories`, `GET /products/**` | Đã đăng nhập (cả User và Admin dùng chung) |
| `POST /categories/**`, `POST /products/**` | Admin (`ROLE_ADMIN`) |
| `/admin/**` | Admin (`ROLE_ADMIN`) |
| Còn lại (`/cart`, `/orders`, `/purchase-history`, `/users/me`) | Đã đăng nhập, chỉ thao tác dữ liệu của chính mình |

### 2.2. Luồng mua hàng

```text
Xem sản phẩm (/products/search, /products/details/{id})
      ├──► Thêm vào giỏ (/cart/items) ──► Đặt từ giỏ (/orders/checkout) ─┐
      │                                                                  ├─► Đơn PENDING (đã trừ kho)
      └──► Mua ngay (/orders) ───────────────────────────────────────────┘
                                                                               │
       Người dùng hủy (chỉ khi PENDING) ◄──────────────────────────────────────┤
       Admin: PENDING ─► SHIPPING ─► DELIVERED ─► ghi Lịch sử mua hàng + tăng lượt bán
              (admin hủy được khi chưa DELIVERED; hủy thì hoàn lại kho)
```

- **Giá do backend tính**: `tổng = giá hiện tại × số lượng`. FE không gửi giá.
- **Đơn hàng lưu snapshot** tên, ảnh, giá lúc mua. Admin sửa/xóa sản phẩm sau đó không ảnh hưởng đơn cũ.
- **Kho**: trừ khi đặt, hoàn khi hủy. Không đủ hàng → lỗi 400.
- **Size**: sản phẩm có danh sách `size` thì khi thêm giỏ/đặt hàng **bắt buộc** gửi 1 size trong danh sách. Sản phẩm không có size thì bỏ qua.
- **Giỏ hàng**: thêm lại cùng sản phẩm + cùng size thì cộng dồn số lượng. Giá trong giỏ là giá **hiện tại** của sản phẩm.
- **Lịch sử mua hàng**: chỉ có đơn đã giao (`DELIVERED`). Người dùng xóa lịch sử không làm mất đơn hàng hay thống kê.
- **Xóa danh mục** → sản phẩm thuộc danh mục đó chuyển về "không có danh mục". **Xóa sản phẩm** → tự xóa khỏi giỏ hàng của mọi người.

---

## 3. Quy ước chung cho FE

### HTTP Method
- Toàn bộ API của hệ thống **chỉ sử dụng `GET` và `POST`** (không dùng `PUT`, `PATCH`, `DELETE`).

### Header
| Header | Khi nào |
|---|---|
| `Content-Type: application/json` | Request có body JSON |
| `Content-Type: multipart/form-data` | Thêm/sửa sản phẩm, danh mục **có kèm file ảnh** (xem [Upload ảnh](#upload-ảnh)) |
| `Authorization: Bearer <accessToken>` | Mọi API trừ nhóm `/auth` công khai |

### Format response
Mọi response (thành công lẫn lỗi) có dạng:
```json
{ "success": true, "message": "Thông báo tiếng Việt", "data": {} }
```
- `message` hiển thị thẳng cho người dùng được (toast/snackbar).
- `data` là `null` khi lỗi hoặc API không có dữ liệu trả về.
- Lỗi validation trả 400, `message` dạng `"<field>: <lỗi>"` (chỉ báo lỗi đầu tiên).

### HTTP status
| Status | Ý nghĩa |
|---|---|
| 200 / 201 | Thành công / tạo mới thành công |
| 400 | Dữ liệu sai, hết hàng, sai size, không thể đổi trạng thái... |
| 401 | Chưa đăng nhập, token sai hoặc hết hạn |
| 403 | Không đủ quyền (gọi API admin), tài khoản chưa kích hoạt hoặc bị khóa |
| 404 | Không tìm thấy (hoặc không phải dữ liệu của bạn) |
| 409 | Trùng dữ liệu (email, tên danh mục) |
| 500 | Lỗi server |

### Kiểu dữ liệu
- `price`, `totalPrice`... là **number** (VNĐ, có thể có 2 số thập phân).
- Thời gian dạng `"2026-11-19T21:40:28.409"`: ISO-8601, **không có múi giờ**, là giờ Việt Nam.
- `{id}` trong URL luôn là số (`1–18` chữ số).

### Phân trang

Mọi API trả **danh sách dài** đều phân trang theo một chuẩn chung:
`/products/search`, `/orders`, `/purchase-history`, `/admin/orders`, `/admin/users`, `/admin/products/low-stock`.

> ⚠️ **Thay đổi so với bản cũ:** các API trên trước đây trả `data` là mảng. Giờ `data` là object, danh sách nằm trong `data.items`.
> `GET /categories`, `GET /cart`, `/admin/stats/*` **không** phân trang, vẫn trả như cũ.

**Query params (dùng chung):**

| Param | Mặc định | Ý nghĩa |
|---|---|---|
| `paginationType` | `offset` | `offset` (theo số trang) hoặc `cursor` (cuộn vô hạn) |
| `size` | `20` | Số item mỗi trang, từ 1 đến 100 |
| `page` | `0` | Chỉ dùng với `offset`. Trang đầu là `0` |
| `cursor` | trống | Chỉ dùng với `cursor`. Lần đầu bỏ trống, các lần sau gửi `nextCursor` của response trước |

Các tham số nối bằng `&`: `/products/search?paginationType=cursor&size=20&keyword=ao`

**Response offset:**
```json
{
  "success": true, "message": "OK",
  "data": {
    "items": [ ... ],
    "paginationType": "offset",
    "size": 20,
    "hasNext": true,
    "page": 0,
    "totalItems": 135,
    "totalPages": 7
  }
}
```

**Response cursor:**
```json
{
  "success": true, "message": "OK",
  "data": {
    "items": [ ... ],
    "paginationType": "cursor",
    "size": 20,
    "hasNext": true,
    "nextCursor": "MTIz"
  }
}
```
- `hasNext = false` (và không có `nextCursor`) nghĩa là đã hết dữ liệu.
- `nextCursor` là chuỗi do server tạo, FE **không tự sinh hay sửa**, chỉ gửi lại nguyên văn.

**Nên dùng loại nào?**

| Màn hình | Loại |
|---|---|
| Danh sách cuộn vô hạn trên app (trang chủ, tìm kiếm, đơn của tôi, lịch sử) | `cursor`. Không bị trùng/sót item khi có dữ liệu mới thêm vào |
| Bảng admin có nút số trang, cần hiện tổng số | `offset` |

Khi đổi bộ lọc (`keyword`, `categoryIds`, `status`...) thì **bỏ `cursor` / về `page=0`** để tải lại từ đầu.

**Lỗi:** `paginationType` sai, `page < 0`, `size` ngoài 1–100, `cursor` không hợp lệ → `400`. `/admin/products/low-stock` chỉ hỗ trợ `offset`, gửi `cursor` → `400`.

**Ví dụ cuộn vô hạn (Kotlin/Retrofit):**
```kotlin
data class PageResponse<T>(
    val items: List<T>,
    val paginationType: String,
    val size: Int,
    val hasNext: Boolean,
    val page: Int? = null,
    val totalItems: Long? = null,
    val totalPages: Int? = null,
    val nextCursor: String? = null,
)

@GET("products/search")
suspend fun searchProducts(
    @Query("paginationType") type: String = "cursor",
    @Query("size") size: Int = 20,
    @Query("cursor") cursor: String? = null,   // null -> Retrofit bỏ param
    @Query("keyword") keyword: String? = null,
    @Query("categoryIds") categoryIds: String? = null, // "1,2,3"
): ApiResponse<PageResponse<ProductSummary>>

// Tải trang tiếp: chỉ gọi khi hasNext == true, truyền cursor = lastPage.nextCursor
```

### Upload ảnh

Ảnh được lưu trên **Cloudinary**, DB chỉ lưu **link** (`https://res.cloudinary.com/...`). Mọi trường `image` trong response là link này, FE hiển thị thẳng (Glide/Coil).

API thêm/sửa **sản phẩm** và **danh mục** nhận 2 kiểu body, cùng URL, server phân biệt theo `Content-Type`:

| Kiểu | Khi nào | Body |
|---|---|---|
| `application/json` | Không đổi ảnh (hoặc tự có sẵn link ảnh) | JSON như cũ |
| `multipart/form-data` | Có chọn file ảnh từ máy | part `data` + part `image` |

**Các part của multipart:**

| Part | Content-Type của part | Bắt buộc | Nội dung |
|---|---|---|---|
| `data` | **`application/json`** | Có | JSON giống hệt body kiểu JSON (`ProductRequest` / `CategoryRequest`) |
| `image` | `image/*` (jpg, png, webp...) | Không | File ảnh, tối đa **10MB** |

- Có gửi `image` → server upload lên Cloudinary và dùng link đó, **bỏ qua** trường `image` trong `data`.
- Không gửi `image` → xử lý trường `image` trong `data` như kiểu JSON (không gửi = giữ nguyên, `""` = xóa ảnh).
- Part `data` **phải** có Content-Type `application/json`, nếu không sẽ lỗi `415`.
- File không phải ảnh → `400 File tải lên phải là ảnh`. Quá 10MB → `413`. Cloudinary lỗi → `502`.

**Ví dụ Kotlin/Retrofit:**
```kotlin
@Multipart
@POST("products")
suspend fun createProduct(
    @Part("data") data: RequestBody,
    @Part image: MultipartBody.Part?,
): ApiResponse<ProductDetail>

@Multipart
@POST("products/{id}/update")
suspend fun updateProduct(
    @Path("id") id: Long,
    @Part("data") data: RequestBody,
    @Part image: MultipartBody.Part?,
): ApiResponse<ProductDetail>

// Tạo part:
val data = gson.toJson(productRequest).toRequestBody("application/json".toMediaType())
val image = file?.let {
    MultipartBody.Part.createFormData("image", it.name, it.asRequestBody("image/*".toMediaType()))
}
api.createProduct(data, image)
```

**Ví dụ curl:**
```bash
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -F 'data={"name":"Áo thun","price":150000,"quantity":20};type=application/json' \
  -F 'image=@ao.jpg;type=image/jpeg'
```

### Xử lý token hết hạn
```text
API trả 401 "Access token đã hết hạn"
   └─► POST /auth/refresh (gửi cả refreshToken và accessToken cũ)
          ├─ OK  ─► lưu CẶP TOKEN MỚI, gọi lại API
          └─ lỗi ─► xóa token, về màn đăng nhập
```
⚠️ Mỗi refresh token chỉ dùng **1 lần**. Gửi lại token đã dùng sẽ bị coi là đánh cắp và **toàn bộ phiên bị thu hồi**. Khi nhiều request cùng nhận 401, FE chỉ gọi refresh **một lần**, các request khác chờ token mới.

---

## 4. API xác thực (`/auth`)

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| POST | `/auth/register` | `{email, password, fullName, phone?}` | `User` (status `PENDING`), 201 |
| POST | `/auth/verify-otp` | `{email, otp}` | `User` (status `ACTIVE`) |
| POST | `/auth/resend-otp` | `{email}` | `null` |
| POST | `/auth/login` | `{email, password}` | `AuthResponse` |
| POST | `/auth/refresh` | `{refreshToken, accessToken}` | `AuthResponse` (cặp token mới) |
| POST | `/auth/logout` | `{refreshToken}` (có thể bỏ trống) | `null`, luôn 200 |
| GET | `/auth/me` | | `User` (cần token) |

**Ràng buộc:** `password` 6–50 ký tự; `fullName` ≤ 100 ký tự; `phone` trống hoặc 10 số bắt đầu bằng `0`; `otp` đúng 6 chữ số.

**AuthResponse**
```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "q8VJ0m3k...",
  "tokenType": "Bearer",
  "accessTokenExpiresIn": 3600,
  "refreshTokenExpiresIn": 2592000,
  "user": { "...": "User" }
}
```

**User**
```json
{
  "id": 1,
  "email": "a@gmail.com",
  "fullName": "Nguyễn Văn A",
  "phone": "0987654321",
  "address": "12 Lê Lợi, Q.1, TP.HCM",
  "role": "ROLE_USER",
  "status": "ACTIVE",
  "routine": [],
  "createdAt": "2026-11-17T22:20:07.888"
}
```

**Lỗi đáng chú ý**
| API | Status | message | FE xử lý |
|---|---|---|---|
| register | 409 | Email đã được sử dụng... | |
| verify-otp | 400 | Mã OTP không chính xác (còn N lần thử) | Cho nhập lại |
| verify-otp | 400 | Đã nhập sai quá 5 lần / OTP hết hạn | Hiện nút "Gửi lại mã" |
| login | 401 | Email hoặc mật khẩu không chính xác | |
| login | 403 | Tài khoản chưa được kích hoạt... | Gọi `resend-otp`, sang màn OTP |
| login | 403 | Tài khoản của bạn đã bị khóa | |

> Email `PENDING` gọi lại `register` sẽ cập nhật thông tin và gửi OTP mới, không báo lỗi.

---

## 5. API người dùng (cần đăng nhập)

### 5.1. Danh mục

| Method | Endpoint | Kết quả `data` |
|---|---|---|
| GET | `/categories` | `Category[]` (sắp theo tên) |

```json
{ "id": 1, "name": "Áo", "image": "https://..." }
```

### 5.2. Sản phẩm (dùng chung cho cả User và Admin)

| Method | Endpoint | Mô tả | Kết quả `data` |
|---|---|---|---|
| GET | `/products/search?keyword=&categoryIds=&paginationType=&size=&page=&cursor=` | Tìm kiếm / lấy danh sách sản phẩm, mới nhất trước ([phân trang](#phân-trang)) | `PageResponse<ProductSummary>` |
| GET | `/products/details/{id}` | Chi tiết sản phẩm | `ProductDetail` |

**Bộ lọc `GET /products/search`:**

| Param | Ý nghĩa |
|---|---|
| `keyword` | Tìm theo tên, không phân biệt hoa/thường. Bỏ trống / `"null"` = không lọc |
| `categoryIds` | Một hoặc nhiều id danh mục, cách nhau bởi dấu phẩy: `categoryIds=1,2,3`. Bỏ trống = mọi danh mục. Có id không phải số → `400` |

- Có cả `keyword` và `categoryIds` → lọc kết hợp (tên chứa keyword **và** thuộc một trong các danh mục).
- Đổi tên so với bản cũ: `categoryId` → `categoryIds`.

**ProductSummary**
```json
{
  "id": 1,
  "name": "Áo thun",
  "price": 150000,
  "image": "https://...",
  "soldCount": 5,
  "forAI": { "tags": ["basic", "summer"] }
}
```

**ProductDetail**
```json
{
  "id": 1,
  "name": "Áo thun",
  "price": 150000,
  "description": "Cotton 100%",
  "quantity": 20,
  "soldCount": 5,
  "image": "https://...",
  "size": ["S", "M", "L"],
  "categoryId": 1,
  "categoryName": "Áo",
  "forAI": { "tags": ["basic", "summer"] },
  "createdAt": "...",
  "updatedAt": "..."
}
```
`quantity` là số còn trong kho. `size` là `[]` nếu sản phẩm không có size. `forAI` có thể là `null`.

### 5.3. Giỏ hàng

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| GET | `/cart` | | `Cart` |
| POST | `/cart/items` | `{productId, quantity, size?}` | `Cart` |
| POST | `/cart/items/{itemId}/update` | `{quantity?, size?}` (gửi trường nào sửa trường đó) | `Cart` |
| POST | `/cart/items/{itemId}/delete` | | `Cart` |
| POST | `/cart/clear` | | `null` (xóa hết giỏ) |

`quantity` từ 1 đến 1000 và không vượt quá số trong kho. Các API thêm/sửa/xóa đều trả về giỏ hàng mới nhất, FE không cần gọi lại `GET /cart`.

**Cart**
```json
{
  "items": [
    {
      "id": 7, "productId": 1, "name": "Áo thun", "image": "https://...", "size": "M",
      "unitPrice": 150000, "quantity": 2, "totalPrice": 300000
    }
  ],
  "totalQuantity": 2,
  "totalPrice": 300000
}
```
`id` của item là `itemId` dùng cho `/cart/items/{itemId}/update` và `/delete`, khác với `productId`.

### 5.4. Đơn hàng

| Method | Endpoint | Body | Mô tả | Kết quả `data` |
|---|---|---|---|---|
| POST | `/orders` | `{productId, quantity, size?}` | Mua ngay 1 sản phẩm | `Order`, 201 |
| POST | `/orders/checkout` | `{cartItemIds?: [7, 8]}` | Đặt từ giỏ. Bỏ trống `cartItemIds` (hoặc không gửi body) = đặt cả giỏ. Mỗi sản phẩm thành 1 đơn; các dòng đã đặt bị xóa khỏi giỏ | `Order[]`, 201 |
| GET | `/orders?status=PENDING&paginationType=&size=&page=&cursor=` | | Đơn của tôi, mới nhất trước. `status` tùy chọn ([phân trang](#phân-trang)) | `PageResponse<Order>` |
| GET | `/orders/{id}` | | Chi tiết 1 đơn | `Order` |
| POST | `/orders/{id}/cancel` | | Hủy đơn, chỉ khi `PENDING` | `Order` |

**Order**
```json
{
  "id": 15, "productId": 1, "name": "Áo thun", "image": "https://...", "size": "M",
  "unitPrice": 150000, "quantity": 2, "totalPrice": 300000,
  "status": "PENDING", "createdAt": "..."
}
```

| `status` | Hiển thị gợi ý |
|---|---|
| `PENDING` | Chờ xác nhận (hiện nút Hủy) |
| `SHIPPING` | Đang giao |
| `DELIVERED` | Đã giao |
| `CANCELLED` | Đã hủy |

**Lỗi thường gặp:** `400 Sản phẩm "..." chỉ còn N trong kho`, `400 Vui lòng chọn size: S, M, L`, `400 Chỉ hủy được đơn đang chờ xác nhận`, `400 Giỏ hàng trống`.
Checkout nhiều sản phẩm mà 1 sản phẩm lỗi thì **không đơn nào được tạo** và giỏ giữ nguyên.

### 5.5. Lịch sử mua hàng

| Method | Endpoint | Kết quả `data` |
|---|---|---|
| GET | `/purchase-history?paginationType=&size=&page=&cursor=` | `PageResponse<PurchaseHistory>`, mới nhất trước ([phân trang](#phân-trang)) |
| POST | `/purchase-history/{id}/delete` | `null` |
| POST | `/purchase-history/clear` | `null` (xóa toàn bộ) |

```json
{
  "id": 3, "orderId": 15, "productId": 1, "name": "Áo thun", "image": "https://...", "size": "M",
  "unitPrice": 150000, "quantity": 2, "totalPrice": 300000, "purchasedAt": "..."
}
```

### 5.6. Thông tin cá nhân, Routine AI và thống kê

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| GET | `/users/me` | | `User` (có `routine`) |
| POST | `/users/me` | `{fullName?, phone?, address?}` | `User` |
| GET | `/users/me/stats` | | `UserStats` |
| GET | `/users/me/for-ai` | | `List<Object>` (mảng `routine` hiện tại) |
| POST | `/users/me/for-ai` | `{"routine": [...]}` | `List<Object>` (mảng `routine` sau khi lưu) |

- `POST /users/me`: gửi trường nào sửa trường đó. `phone`/`address` gửi `""` để xóa. `phone` phải là 10 số bắt đầu bằng `0`, `address` ≤ 255 ký tự.
- `POST /users/me/for-ai`: thêm mới hoặc cập nhật đè trường `routine` (lưu dạng mảng JSON `jsonb` trong bảng `users`, hỗ trợ mảng chuỗi hoặc object). **Không có API xóa**, trường `routine` bắt buộc phải là mảng (không nhận `null`).

**UserStats**
```json
{
  "totalSpent": 1250000,
  "purchasedOrders": 4,
  "cartItems": 2,
  "shippingOrders": 1,
  "pendingOrders": 1
}
```
| Field | Ý nghĩa |
|---|---|
| `totalSpent` | Tổng tiền các đơn đã giao |
| `purchasedOrders` | Số đơn đã giao |
| `cartItems` | Số dòng trong giỏ hàng |
| `shippingOrders` | Số đơn đang giao |
| `pendingOrders` | Số đơn chờ xác nhận |

---

## 6. API admin (cần `ROLE_ADMIN`)

User thường gọi các API này nhận **403**.
Để **xem danh sách / chi tiết** danh mục và sản phẩm, Admin dùng chung các API ở mục 5 (`GET /categories`, `GET /products/search`, `GET /products/details/{id}`).

### 6.1. Quản lý danh mục

| Method | Endpoint | Body |
|---|---|---|
| POST | `/categories` | JSON `{name, image?}` **hoặc** multipart (`data` = `{name}`, `image` = file) |
| POST | `/categories/{id}/update` | Như trên (không gửi `image` = giữ nguyên, `""` = xóa ảnh) |
| POST | `/categories/{id}/delete` | |

`name` bắt buộc, ≤ 100 ký tự, không trùng (409). Trả về `Category`. Upload ảnh: xem [Upload ảnh](#upload-ảnh).

### 6.2. Quản lý sản phẩm

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| POST | `/products` | JSON `ProductRequest` **hoặc** multipart (`data` = `ProductRequest`, `image` = file) | `AdminProduct`, 201 |
| POST | `/products/{id}/update` | Như trên | `AdminProduct` |
| POST | `/products/{id}/delete` | | `null` |
| GET | `/admin/products/low-stock?threshold=5&size=&page=` | | `PageResponse<{id, name, image, price, soldCount, quantity}>`: sản phẩm còn ≤ `threshold` món, ít nhất trước. **Chỉ `offset`** |

**ProductRequest**
```json
{
  "name": "Áo thun",
  "price": 150000,
  "quantity": 20,
  "description": "Cotton 100%",
  "image": "https://...",
  "size": ["S", "M", "L"],
  "categoryId": 1,
  "soldCount": 0,
  "forAI": { "tags": ["basic", "summer"] }
}
```
| Field | Bắt buộc | Khi sửa (`/products/{id}/update`) |
|---|---|---|
| `name` (≤ 255), `price` (≥ 0), `quantity` (≥ 0) | Có | Bắt buộc gửi lại |
| `description`, `soldCount` | Không | Không gửi = giữ nguyên |
| `image` (≤ 2048) | Không | Không gửi = giữ nguyên, `""` = xóa |
| `size` (mảng, mỗi phần tử ≤ 50 ký tự) | Không | Không gửi = giữ nguyên, `[]` = xóa hết |
| `categoryId` | Không | Không gửi = giữ nguyên, `0` = bỏ danh mục |
| `forAI` (JSON bất kỳ) | Không | Không gửi = giữ nguyên, `null` = xóa |

`AdminProduct` có cùng cấu trúc trường với `ProductDetail`. Upload file ảnh: xem [Upload ảnh](#upload-ảnh).

### 6.3. Quản lý đơn hàng

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| GET | `/admin/orders?status=&userId=&paginationType=&size=&page=&cursor=` | | `PageResponse<AdminOrder>` (lọc tùy chọn, mới nhất trước) |
| GET | `/admin/orders/{id}` | | `AdminOrder` |
| POST | `/admin/orders/{id}/status` | `{status}` | `AdminOrder` |

Chuyển trạng thái hợp lệ: `PENDING → SHIPPING | CANCELLED`, `SHIPPING → DELIVERED | CANCELLED`. Sai luồng → 400.

**AdminOrder** = `Order` + thông tin người nhận:
```json
{
  "...": "các trường của Order",
  "userId": 3, "userEmail": "a@gmail.com", "userFullName": "Nguyễn Văn A",
  "userPhone": "0987654321", "userAddress": "12 Lê Lợi, Q.1",
  "updatedAt": "...", "deliveredAt": null
}
```

### 6.4. Quản lý người dùng

| Method | Endpoint | Body | Kết quả `data` |
|---|---|---|---|
| GET | `/admin/users?keyword=&status=&paginationType=&size=&page=&cursor=` | | `PageResponse<User>`. `keyword` tìm theo email, họ tên, SĐT |
| GET | `/admin/users/{id}` | | `{ user: User, stats: UserStats }` |
| POST | `/admin/users/{id}/status` | `{"status": "BLOCKED"}` hoặc `"ACTIVE"` | `User` |

Không thể tự khóa mình hoặc khóa admin khác.

### 6.5. Thống kê

| Method | Endpoint | Kết quả `data` |
|---|---|---|
| GET | `/admin/stats/dashboard` | `Dashboard` |
| GET | `/admin/stats/top-products?limit=10` | Sản phẩm bán chạy (tối đa 50): `{id, name, image, price, soldCount, quantity}[]` |
| GET | `/admin/stats/categories` | Số sản phẩm mỗi danh mục: `{id, name, image, productCount}[]` |

**Dashboard**
```json
{
  "totalRevenue": 12500000,
  "revenueToday": 300000,
  "revenueThisMonth": 4200000,
  "totalOrders": 58,
  "ordersByStatus": { "PENDING": 5, "SHIPPING": 3, "DELIVERED": 45, "CANCELLED": 5 },
  "totalUsers": 120, "activeUsers": 110, "blockedUsers": 2, "newUsersThisMonth": 15,
  "totalProducts": 40, "outOfStockProducts": 3, "totalCategories": 6
}
```
Doanh thu chỉ tính đơn đã giao.

---

## 7. Cấu trúc code

Mỗi tầng chia theo tính năng; interface ở gốc, class triển khai trong `impl/`.

```text
com.example.ecom.backend
├── config/        SecurityConfig (phân quyền), JwtConfig, AppConfig, CloudinaryConfig
├── security/      CurrentUser (lấy userId từ token), xử lý lỗi 401/403
├── controller/    auth, category, product, cart, order, history, user, admin
├── service/       nghiệp vụ tương ứng + email, token, storage (upload ảnh Cloudinary)
├── repository/    Spring Data JPA
├── entity/        user, otp, token, category, product, cart, order, history
├── dto/           request/response theo tính năng; common/ApiResponse, PageParams, PageResponse (phân trang)
└── exception/     ApiException + GlobalExceptionHandler
```

**Bảng trong DB:** `users`, `otp_tokens`, `refresh_tokens`, `categories`, `products`, `cart_items`, `orders`, `purchase_histories`.
