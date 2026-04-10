import { useEffect, useState } from 'react';
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';

const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080';

const defaultSession = {
  authenticated: false,
  username: '',
  loginTime: '',
  roles: [],
  theme: 'light',
};

async function apiRequest(path, options = {}) {
  const merged = {
    credentials: 'include',
    ...options,
  };

  if (options.body && !options.headers) {
    merged.headers = { 'Content-Type': 'application/json' };
  }

  const response = await fetch(`${API_BASE}${path}`, merged);

  const contentType = response.headers.get('content-type') || '';
  const isJson = contentType.includes('application/json');
  const payload = isJson ? await response.json() : await response.text();

  if (!response.ok) {
    const message = typeof payload === 'object' && payload?.message ? payload.message : `Request failed: ${response.status}`;
    throw new Error(message);
  }

  return payload;
}

function App() {
  const navigate = useNavigate();
  const [session, setSession] = useState(defaultSession);
  const [banner, setBanner] = useState('');

  const refreshSession = async () => {
    try {
      const data = await apiRequest('/api/session');
      setSession({
        authenticated: Boolean(data.authenticated),
        username: data.username || '',
        loginTime: data.loginTime || '',
        roles: data.roles || [],
        theme: data.theme || 'light',
      });
    } catch {
      setSession(defaultSession);
    }
  };

  useEffect(() => {
    refreshSession();
  }, []);

  useEffect(() => {
    document.body.setAttribute('data-theme', session.theme || 'light');
  }, [session.theme]);

  const logout = async () => {
    try {
      await apiRequest('/api/logout', { method: 'POST' });
      await refreshSession();
      setBanner('Đã đăng xuất.');
      navigate('/login');
    } catch (error) {
      setBanner(error.message);
    }
  };

  const isAdmin = session.roles.includes('ROLE_ADMIN');

  return (
    <div className="app-shell">
      <header className="topbar">
        <div>
          <h1>Mini Shop Sach</h1>
          <p className="subtitle">Phiên bản ReactJS + Spring Security Session</p>
        </div>
        <nav>
          <Link to="/">Home</Link>
          <Link to="/products">Sản phẩm</Link>
          <Link to="/cart">Giỏ hàng</Link>
          <Link to="/profile">Profile</Link>
          {isAdmin && <Link to="/admin">Quản trị</Link>}
          {!session.authenticated && <Link to="/login">Đăng nhập</Link>}
          {session.authenticated && (
            <button type="button" className="ghost" onClick={logout}>
              Đăng xuất
            </button>
          )}
        </nav>
      </header>

      {banner && <div className="banner">{banner}</div>}

      <Routes>
        <Route
          path="/"
          element={<HomePage session={session} refreshSession={refreshSession} setBanner={setBanner} />}
        />
        <Route
          path="/login"
          element={<LoginPage session={session} refreshSession={refreshSession} setBanner={setBanner} />}
        />
        <Route
          path="/profile"
          element={<ProfilePage session={session} setBanner={setBanner} />}
        />
        <Route
          path="/products"
          element={<ProductsPage setBanner={setBanner} />}
        />
        <Route path="/cart" element={<CartPage session={session} setBanner={setBanner} />} />
        <Route path="/admin" element={<AdminPage session={session} setBanner={setBanner} />} />
      </Routes>
    </div>
  );
}

function HomePage({ session, refreshSession, setBanner }) {
  const applyTheme = async (theme) => {
    try {
      const response = await fetch(`${API_BASE}/set-theme/${theme}`, {
        method: 'GET',
        credentials: 'include',
      });

      if (!response.ok) {
        throw new Error('Theme chỉ chấp nhận light hoặc dark.');
      }

      await refreshSession();
      setBanner(`Đã đổi theme sang ${theme}.`);
    } catch (error) {
      setBanner(error.message);
    }
  };

  return (
    <section className="card">
      <h2>Mini Profile App</h2>
      {!session.authenticated && <p>Bạn chưa đăng nhập</p>}
      {session.authenticated && <p>Xin chào, {session.username}</p>}
      <p>Theme hiện tại: <strong>{session.theme}</strong></p>
      <div className="row">
        <button type="button" onClick={() => applyTheme('light')}>Light</button>
        <button type="button" onClick={() => applyTheme('dark')}>Dark</button>
      </div>
      <p className="hint">Backend route bắt buộc đang dùng: /set-theme/:theme, /login, /profile, /logout.</p>
    </section>
  );
}

function LoginPage({ session, refreshSession, setBanner }) {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [loading, setLoading] = useState(false);

  if (session.authenticated) {
    return <Navigate to="/profile" replace />;
  }

  const submit = async (event) => {
    event.preventDefault();
    setLoading(true);

    try {
      await apiRequest('/api/login', {
        method: 'POST',
        body: JSON.stringify({ username }),
      });
      await refreshSession();
      setBanner('Đăng nhập thành công.');
      navigate('/profile');
    } catch (error) {
      setBanner(error.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="card narrow">
      <h2>Đăng nhập</h2>
      <form onSubmit={submit}>
        <label htmlFor="username">Username</label>
        <input
          id="username"
          value={username}
          onChange={(event) => setUsername(event.target.value)}
          placeholder="Nhập username (dùng admin để vào trang quản trị)"
          required
        />
        <button type="submit" disabled={loading}>{loading ? 'Đang xử lý...' : 'Đăng nhập'}</button>
      </form>
    </section>
  );
}

function ProfilePage({ session, setBanner }) {
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);

  useEffect(() => {
    let active = true;

    const loadProfile = async () => {
      try {
        const data = await apiRequest('/api/profile');
        if (active) {
          setProfile(data);
        }
      } catch {
        if (active) {
          setBanner('Bạn cần đăng nhập trước khi vào profile.');
          navigate('/login');
        }
      }
    };

    loadProfile();

    return () => {
      active = false;
    };
  }, [navigate, setBanner]);

  if (!session.authenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <section className="card">
      <h2>Trang cá nhân</h2>
      {!profile && <p>Đang tải...</p>}
      {profile && (
        <ul>
          <li>Username: <strong>{profile.username}</strong></li>
          <li>Thời điểm đăng nhập: <strong>{profile.loginTime}</strong></li>
          <li>Số lần truy cập profile trong phiên: <strong>{profile.profileVisitCount}</strong></li>
        </ul>
      )}
      <p className="hint">F5 ở backend /profile cũng tăng bộ đếm theo đúng yêu cầu đề bài.</p>
    </section>
  );
}

function ProductsPage({ setBanner }) {
  const [products, setProducts] = useState([]);

  useEffect(() => {
    let active = true;

    const loadProducts = async () => {
      try {
        const data = await apiRequest('/api/products');
        if (active) {
          setProducts(data);
        }
      } catch (error) {
        setBanner(error.message);
      }
    };

    loadProducts();

    return () => {
      active = false;
    };
  }, [setBanner]);

  const addToCart = async (productId) => {
    try {
      await apiRequest('/api/cart/add', {
        method: 'POST',
        body: JSON.stringify({ productId, quantity: 1 }),
      });
      setBanner('Đã thêm sản phẩm vào giỏ hàng.');
    } catch (error) {
      setBanner(`Không thể thêm giỏ hàng: ${error.message}`);
    }
  };

  return (
    <section className="grid">
      {products.map((product) => (
        <article className="card" key={product.id}>
          <h3>{product.name}</h3>
          <p>{product.description}</p>
          <p className="price">{new Intl.NumberFormat('vi-VN').format(product.price)} đ</p>
          <button type="button" onClick={() => addToCart(product.id)}>Thêm vào giỏ</button>
        </article>
      ))}
    </section>
  );
}

function CartPage({ session, setBanner }) {
  const [cart, setCart] = useState(null);

  useEffect(() => {
    let active = true;

    const loadCart = async () => {
      try {
        const data = await apiRequest('/api/cart');
        if (active) {
          setCart(data);
        }
      } catch {
        if (active) {
          setBanner('Bạn cần đăng nhập để xem giỏ hàng.');
        }
      }
    };

    loadCart();

    return () => {
      active = false;
    };
  }, [setBanner]);

  if (!session.authenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <section className="card">
      <h2>Giỏ hàng</h2>
      {!cart && <p>Đang tải...</p>}
      {cart && cart.items.length === 0 && <p>Chưa có sản phẩm trong giỏ.</p>}
      {cart && cart.items.length > 0 && (
        <>
          <table>
            <thead>
              <tr>
                <th>Sản phẩm</th>
                <th>Số lượng</th>
                <th>Đơn giá</th>
                <th>Thành tiền</th>
              </tr>
            </thead>
            <tbody>
              {cart.items.map((item) => (
                <tr key={item.productId}>
                  <td>{item.name}</td>
                  <td>{item.quantity}</td>
                  <td>{new Intl.NumberFormat('vi-VN').format(item.unitPrice)} đ</td>
                  <td>{new Intl.NumberFormat('vi-VN').format(item.lineTotal)} đ</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="price">Tổng: {new Intl.NumberFormat('vi-VN').format(cart.totalPrice)} đ</p>
        </>
      )}
    </section>
  );
}

function AdminPage({ session, setBanner }) {
  const [summary, setSummary] = useState(null);

  useEffect(() => {
    let active = true;

    const loadSummary = async () => {
      try {
        const data = await apiRequest('/api/admin/summary');
        if (active) {
          setSummary(data);
        }
      } catch (error) {
        if (active) {
          setBanner('Bạn cần đăng nhập bằng admin để xem trang quản trị.');
          setSummary(null);
        }
      }
    };

    loadSummary();

    return () => {
      active = false;
    };
  }, [setBanner]);

  if (!session.authenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <section className="card">
      <h2>Trang quản trị</h2>
      {!summary && <p>Đang tải hoặc không có quyền truy cập.</p>}
      {summary && (
        <ul>
          <li>Tổng số sản phẩm: <strong>{summary.totalProducts}</strong></li>
          <li>Mô tả: <strong>{summary.message}</strong></li>
        </ul>
      )}
    </section>
  );
}

export default App;
