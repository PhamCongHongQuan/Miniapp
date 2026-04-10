# Mini Shop Proxy/VPN

Ung dung full-stack gom:
- Backend: Spring Boot + Spring Security (session/cookie)
- Frontend: ReactJS (Vite)

## 1) Chay Backend

```bash
cd backend
mvn spring-boot:run
```

Backend chay tai: `http://localhost:8080`

## 2) Chay Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend chay tai: `http://localhost:5173`

## Tai khoan

- Dang nhap username bat ky => ROLE_USER
- Dang nhap `admin` => ROLE_ADMIN + ROLE_USER

## Route bat buoc (server-rendered)

- `GET /`:
  - Hien thi tieu de `Mini Profile App`
  - Chua dang nhap: `Ban chua dang nhap`
  - Da dang nhap: `Xin chao, <username>`
  - Theme lay tu cookie `theme` (`light`/`dark`)
- `GET /set-theme/{theme}`:
  - Chi nhan `light` hoac `dark`
  - Cookie song 10 phut
- `GET /login`: form nhap username
- `POST /login`: luu `username`, `loginTime` vao session
- `GET /profile`:
  - Chi truy cap khi dang nhap
  - Hien thi username, loginTime, profileVisitCount
  - Moi lan F5 tang bo dem +1
- `GET /logout`:
  - Xoa session
  - Chuyen huong ve `/login`
  - Truy cap lai `/profile` se bi chuyen `/login`

## API cho React

- `GET /api/session`
- `POST /api/login`
- `POST /api/logout`
- `GET /api/profile`
- `GET /api/theme/{theme}`
- `GET /api/products`
- `GET /api/cart`
- `POST /api/cart/add`
- `GET /api/admin/summary` (chi admin)
