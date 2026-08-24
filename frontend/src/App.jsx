import { useState, useEffect, createContext, useContext } from 'react'
import { BrowserRouter, Routes, Route, Navigate, useNavigate, useParams, Link } from 'react-router-dom'
import axios from 'axios'
import './index.css'

// ==================== API Configuration ====================
const API = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api' })

API.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

API.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401 && !window.location.pathname.includes('/login')) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

// ==================== Auth Context ====================
const AuthContext = createContext(null)

function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('user')
    return saved ? JSON.parse(saved) : null
  })

  const login = async (email, password) => {
    const res = await API.post('/auth/login', { email, password })
    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data))
    setUser(data)
    return data
  }

  const register = async (form) => {
    const res = await API.post('/auth/register', form)
    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data))
    setUser(data)
    return data
  }

  const logout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

function useAuth() {
  return useContext(AuthContext)
}

function ProtectedRoute({ children, roles }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />
  return children
}

// ==================== Navbar ====================
function Navbar() {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <nav className="navbar">
      <div className="nav-container">
        <Link to="/" className="nav-logo" onClick={() => setMenuOpen(false)}>
          <span className="logo-icon">🎫</span>
          <span className="logo-text">BookMyTicket</span>
        </Link>
        <button className="menu-toggle" onClick={() => setMenuOpen(!menuOpen)}>
          {menuOpen ? '✕' : '☰'}
        </button>
        <div className={`nav-links ${menuOpen ? 'open' : ''}`}>
          <Link to="/events" onClick={() => setMenuOpen(false)}>Browse Events</Link>
          {user ? (
            <>
              {user.role === 'CUSTOMER' && (
                <>
                  <Link to="/bookings" onClick={() => setMenuOpen(false)}>My Bookings</Link>
                  <Link to="/waitlist" onClick={() => setMenuOpen(false)}>My Waitlist</Link>
                </>
              )}
              {(user.role === 'ORGANISER' || user.role === 'ADMIN') && (
                <>
                  <Link to="/dashboard" onClick={() => setMenuOpen(false)}>Dashboard</Link>
                  <Link to="/events/create" onClick={() => setMenuOpen(false)}>+ Create Event</Link>
                </>
              )}
              {user.role === 'ADMIN' && (
                <Link to="/admin" onClick={() => setMenuOpen(false)}>Admin Panel</Link>
              )}
              <div className="nav-user">
                <span className="user-name">{user.firstName} {user.lastName}</span>
                <span className="user-role">{user.role}</span>
                <button className="btn-logout" onClick={() => { logout(); setMenuOpen(false) }}>Logout</button>
              </div>
            </>
          ) : (
            <>
              <Link to="/login" className="btn-nav" onClick={() => setMenuOpen(false)}>Login</Link>
              <Link to="/register" className="btn-nav btn-primary" onClick={() => setMenuOpen(false)}>Sign Up</Link>
            </>
          )}
        </div>
      </div>
    </nav>
  )
}

// ==================== Home Page ====================
function HomePage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/events?size=6').then(res => {
      setEvents(res.data?.data?.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  return (
    <div className="home-page">
      <section className="hero">
        <div className="hero-content">
          <h1 className="hero-title">
            Book Your <span className="gradient-text">Perfect Seats</span>
          </h1>
          <p className="hero-subtitle">
            Real-time seat selection for movies, concerts, and live shows.
            Enjoy guaranteed seat holding during checkout and instant QR digital tickets.
          </p>
          <div className="hero-actions">
            <Link to="/events" className="btn btn-primary btn-lg">Explore Events</Link>
          </div>
          <div className="hero-stats">
            <div className="stat"><span className="stat-number">🎬</span><span>Movies</span></div>
            <div className="stat"><span className="stat-number">🎵</span><span>Concerts</span></div>
            <div className="stat"><span className="stat-number">🎭</span><span>Live Shows</span></div>
            <div className="stat"><span className="stat-number">⚡</span><span>Real-time Holds</span></div>
          </div>
        </div>
      </section>

      <section className="section">
        <h2 className="section-title">Featured Events</h2>
        {loading ? <LoadingSpinner /> : (
          <div className="event-grid">
            {events.map(event => <EventCard key={event.id} event={event} />)}
            {events.length === 0 && <p className="no-data">No upcoming events found.</p>}
          </div>
        )}
        <div className="section-cta">
          <Link to="/events" className="btn btn-outline">View All Events →</Link>
        </div>
      </section>

      <section className="features-section">
        <h2 className="section-title">Core Platform Architecture</h2>
        <div className="features-grid">
          <div className="feature-card">
            <span className="feature-icon">🔒</span>
            <h3>Pessimistic Seat Locking</h3>
            <p>Guarantees zero double-booking under concurrent traffic using PostgreSQL SELECT FOR UPDATE locks.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">⏱️</span>
            <h3>TTL Expiration Engine</h3>
            <p>Held seats automatically release after 10 minutes if unpaid, making them instantly available to other fans.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">📱</span>
            <h3>Instant QR Entry Pass</h3>
            <p>Every confirmed booking generates a secure, scannable QR ticket stored digitally.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">📋</span>
            <h3>FIFO Auto-Waitlist</h3>
            <p>Sold out? Join the category waitlist. Released seats are automatically offered to the next fan in line.</p>
          </div>
        </div>
      </section>
    </div>
  )
}

// ==================== Event Card ====================
function EventCard({ event }) {
  const priceDisplay = event.minPrice && event.maxPrice
    ? event.minPrice === event.maxPrice
      ? `₹${event.minPrice}`
      : `₹${event.minPrice} - ₹${event.maxPrice}`
    : 'Free'

  return (
    <Link to={`/events/${event.id}`} className="event-card">
      <div className="event-card-badge">{event.eventType}</div>
      <div className="event-card-poster">
        <div className="poster-placeholder">
          {event.eventType === 'MOVIE' ? '🎬' : event.eventType === 'CONCERT' ? '🎵' : '🎭'}
        </div>
      </div>
      <div className="event-card-info">
        <h3 className="event-card-title">{event.title}</h3>
        <div className="event-card-meta">
          <span>📅 {event.eventDate ? new Date(event.eventDate).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : ''}</span>
          <span>🕐 {event.startTime?.substring(0, 5)}</span>
        </div>
        {event.venue && (
          <div className="event-card-venue">📍 {event.venue.name}, {event.venue.city}</div>
        )}
        <div className="event-card-footer">
          <span className="event-price">{priceDisplay}</span>
          <span className={`event-availability ${event.availableSeats === 0 ? 'sold-out' : ''}`}>
            {event.availableSeats === 0 ? 'Sold Out' : `${event.availableSeats} seats left`}
          </span>
        </div>
      </div>
    </Link>
  )
}

// ==================== Events List Page ====================
function EventsPage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [eventType, setEventType] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)

  const loadEvents = () => {
    setLoading(true)
    const params = new URLSearchParams()
    if (search) params.append('search', search)
    if (eventType) params.append('eventType', eventType)
    params.append('page', page)
    params.append('size', 12)

    API.get(`/events?${params}`).then(res => {
      const data = res.data.data
      setEvents(data.content || [])
      setTotalPages(data.totalPages || 0)
      setLoading(false)
    }).catch(() => setLoading(false))
  }

  useEffect(() => { loadEvents() }, [page, eventType])

  return (
    <div className="page-container">
      <h1 className="page-title">Discover Events & Shows</h1>
      <div className="filters">
        <div className="search-bar">
          <input
            type="text"
            placeholder="Search by movie, artist, or event name..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && loadEvents()}
          />
          <button onClick={loadEvents} className="btn btn-primary">Search</button>
        </div>
        <div className="filter-chips">
          {['', 'MOVIE', 'CONCERT', 'OTHER'].map(type => (
            <button
              key={type}
              className={`chip ${eventType === type ? 'active' : ''}`}
              onClick={() => { setEventType(type); setPage(0) }}
            >
              {type || 'All Categories'}
            </button>
          ))}
        </div>
      </div>
      {loading ? <LoadingSpinner /> : (
        <>
          <div className="event-grid">
            {events.map(event => <EventCard key={event.id} event={event} />)}
            {events.length === 0 && <p className="no-data">No events found matching your search.</p>}
          </div>
          {totalPages > 1 && (
            <div className="pagination">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Previous</button>
              <span>Page {page + 1} of {totalPages}</span>
              <button disabled={page >= totalPages - 1} onClick={() => setPage(p => p + 1)}>Next →</button>
            </div>
          )}
        </>
      )}
    </div>
  )
}

// ==================== Create Event Page ====================
function CreateEventPage() {
  const navigate = useNavigate()
  const [venues, setVenues] = useState([])
  const [selectedVenue, setSelectedVenue] = useState(null)
  const [venueCategories, setVenueCategories] = useState([])
  const [pricing, setPricing] = useState({})
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [form, setForm] = useState({
    title: '',
    description: '',
    eventType: 'MOVIE',
    posterUrl: '',
    eventDate: '',
    startTime: '19:00',
    endTime: '22:00',
    venueId: ''
  })

  useEffect(() => {
    API.get('/venues').then(res => {
      const list = res.data?.data || []
      setVenues(list)
      if (list.length > 0) {
        setForm(f => ({ ...f, venueId: list[0].id }))
      }
    }).catch(() => {})
  }, [])

  useEffect(() => {
    if (!form.venueId) return
    const v = venues.find(item => item.id.toString() === form.venueId.toString())
    setSelectedVenue(v)

    API.get(`/venues/${form.venueId}/categories`).then(res => {
      const cats = res.data?.data || []
      setVenueCategories(cats)
      const initialPricing = {}
      cats.forEach(c => { initialPricing[c.id] = 150 })
      setPricing(initialPricing)
    }).catch(() => {})
  }, [form.venueId, venues])

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.venueId) {
      setError('Please select a venue')
      return
    }
    setLoading(true)
    setError('')
    try {
      const payload = {
        title: form.title,
        description: form.description,
        eventType: form.eventType,
        posterUrl: form.posterUrl,
        eventDate: form.eventDate,
        startTime: form.startTime.length === 5 ? form.startTime + ':00' : form.startTime,
        endTime: form.endTime ? (form.endTime.length === 5 ? form.endTime + ':00' : form.endTime) : null,
        venueId: parseInt(form.venueId),
        categoryPricing: pricing
      }
      const res = await API.post('/events', payload)
      navigate(`/events/${res.data.data.id}`)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create event')
    }
    setLoading(false)
  }

  return (
    <div className="page-container">
      <div className="auth-card" style={{ maxWidth: '650px', margin: '0 auto' }}>
        <h1>Create New Event</h1>
        <p className="auth-subtitle">Publish a movie, concert, or show with custom seat pricing</p>
        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Event Title</label>
            <input
              type="text"
              required
              placeholder="e.g. Inception 10th Anniversary Screening"
              value={form.title}
              onChange={e => setForm({ ...form, title: e.target.value })}
            />
          </div>

          <div className="form-row">
            <div className="form-group">
              <label>Event Type</label>
              <select value={form.eventType} onChange={e => setForm({ ...form, eventType: e.target.value })}>
                <option value="MOVIE">Movie</option>
                <option value="CONCERT">Concert</option>
                <option value="OTHER">Other Event</option>
              </select>
            </div>
            <div className="form-group">
              <label>Select Venue</label>
              <select value={form.venueId} onChange={e => setForm({ ...form, venueId: e.target.value })}>
                {venues.map(v => (
                  <option key={v.id} value={v.id}>{v.name} ({v.city}) - Capacity: {v.totalCapacity}</option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label>Event Date</label>
              <input
                type="date"
                required
                value={form.eventDate}
                onChange={e => setForm({ ...form, eventDate: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label>Start Time</label>
              <input
                type="time"
                required
                value={form.startTime}
                onChange={e => setForm({ ...form, startTime: e.target.value })}
              />
            </div>
          </div>

          <div className="form-group">
            <label>Description</label>
            <textarea
              rows="3"
              style={{ width: '100%', background: 'var(--bg-surface)', border: '1px solid var(--border-subtle)', borderRadius: 'var(--radius-sm)', padding: '10px', color: 'var(--text-primary)' }}
              placeholder="Event highlights, age restrictions, directions..."
              value={form.description}
              onChange={e => setForm({ ...form, description: e.target.value })}
            />
          </div>

          {venueCategories.length > 0 && (
            <div style={{ marginTop: '16px', marginBottom: '20px' }}>
              <label style={{ display: 'block', marginBottom: '8px', fontWeight: 'bold' }}>Seat Category Pricing (₹)</label>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(180px, 1fr))', gap: '12px' }}>
                {venueCategories.map(cat => (
                  <div key={cat.id} style={{ background: 'var(--bg-surface)', padding: '10px', borderRadius: '8px', border: '1px solid var(--border-subtle)' }}>
                    <span style={{ fontSize: '13px', fontWeight: 600, display: 'block', marginBottom: '4px' }}>{cat.name}</span>
                    <input
                      type="number"
                      min="0"
                      step="10"
                      value={pricing[cat.id] || 0}
                      onChange={e => setPricing({ ...pricing, [cat.id]: parseFloat(e.target.value) || 0 })}
                      style={{ width: '100%', padding: '6px', borderRadius: '4px', background: 'var(--bg-card)', color: '#fff', border: '1px solid var(--border)' }}
                    />
                  </div>
                ))}
              </div>
            </div>
          )}

          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Publishing Event...' : '🚀 Publish Event & Inventory'}
          </button>
        </form>
      </div>
    </div>
  )
}

// ==================== Event Detail + Seat Map ====================
function EventDetailPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const { id: eventId } = useParams()
  const [event, setEvent] = useState(null)
  const [seats, setSeats] = useState([])
  const [selectedSeats, setSelectedSeats] = useState([])
  const [holdResponse, setHoldResponse] = useState(null)
  const [countdown, setCountdown] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionLoading, setActionLoading] = useState(false)

  const fetchEventData = () => {
    Promise.all([
      API.get(`/events/${eventId}`),
      API.get(`/events/${eventId}/seats`)
    ]).then(([eventRes, seatsRes]) => {
      setEvent(eventRes.data.data)
      setSeats(seatsRes.data.data || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }

  useEffect(() => {
    fetchEventData()
  }, [eventId])

  // Real-time seat updates via 3-second polling
  useEffect(() => {
    const interval = setInterval(() => {
      API.get(`/events/${eventId}/seats`).then(res => {
        setSeats(res.data.data || [])
      }).catch(() => {})
    }, 3000)
    return () => clearInterval(interval)
  }, [eventId])

  // Countdown timer for seat hold
  useEffect(() => {
    if (!holdResponse) return
    const expiresAt = new Date(holdResponse.expiresAt).getTime()
    const timer = setInterval(() => {
      const remaining = Math.max(0, Math.floor((expiresAt - Date.now()) / 1000))
      setCountdown(remaining)
      if (remaining <= 0) {
        clearInterval(timer)
        setHoldResponse(null)
        setSelectedSeats([])
        setError('Your seat hold has expired. Please pick your seats again.')
        fetchEventData()
      }
    }, 1000)
    return () => clearInterval(timer)
  }, [holdResponse])

  const toggleSeat = (seat) => {
    if (seat.status !== 'AVAILABLE') return
    if (holdResponse) return
    setSelectedSeats(prev =>
      prev.find(s => s.id === seat.id)
        ? prev.filter(s => s.id !== seat.id)
        : [...prev, seat]
    )
  }

  const holdSeats = async () => {
    if (!user) { navigate('/login'); return }
    if (selectedSeats.length === 0) return
    setActionLoading(true)
    setError('')
    try {
      const res = await API.post(`/events/${eventId}/holds`, {
        eventId: parseInt(eventId),
        eventSeatIds: selectedSeats.map(s => s.id)
      })
      setHoldResponse(res.data.data)
      const seatsRes = await API.get(`/events/${eventId}/seats`)
      setSeats(seatsRes.data.data || [])
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to hold seats')
      setSelectedSeats([])
      fetchEventData()
    }
    setActionLoading(false)
  }

  const confirmBooking = async () => {
    setActionLoading(true)
    setError('')
    try {
      const res = await API.post('/bookings', {
        eventId: parseInt(eventId),
        eventSeatIds: holdResponse.heldSeatIds
      })
      navigate(`/bookings/${res.data.data.id}`)
    } catch (err) {
      setError(err.response?.data?.message || 'Booking confirmation failed')
      setHoldResponse(null)
      setSelectedSeats([])
      fetchEventData()
    }
    setActionLoading(false)
  }

  const releaseHold = async () => {
    try {
      await API.delete(`/events/${eventId}/holds`)
    } catch {}
    setHoldResponse(null)
    setSelectedSeats([])
    fetchEventData()
  }

  if (loading) return <LoadingSpinner />
  if (!event) return <div className="page-container"><p>Event not found</p></div>

  const seatsByRow = {}
  seats.forEach(seat => {
    if (!seatsByRow[seat.rowLabel]) seatsByRow[seat.rowLabel] = []
    seatsByRow[seat.rowLabel].push(seat)
  })
  Object.values(seatsByRow).forEach(row => row.sort((a, b) => a.colNumber - b.colNumber))

  const categories = {}
  seats.forEach(s => {
    if (!categories[s.categoryId]) {
      categories[s.categoryId] = { name: s.categoryName, color: s.categoryColor, price: s.price }
    }
  })

  const totalPrice = selectedSeats.reduce((sum, s) => sum + parseFloat(s.price || 0), 0)

  return (
    <div className="page-container">
      <div className="event-detail">
        <div className="event-header">
          <div>
            <span className="badge">{event.eventType}</span>
            <h1 className="event-title">{event.title}</h1>
            {event.description && <p className="event-description">{event.description}</p>}
            <div className="event-info-grid">
              <div>📅 {event.eventDate ? new Date(event.eventDate).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) : ''}</div>
              <div>🕐 {event.startTime?.substring(0, 5)}{event.endTime ? ` - ${event.endTime.substring(0, 5)}` : ''}</div>
              {event.venue && <div>📍 {event.venue.name}, {event.venue.city}</div>}
              <div>💺 {event.availableSeats} / {event.totalSeats} seats available</div>
            </div>
          </div>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        {/* Seat Map */}
        <div className="seat-map-container">
          <h2 className="section-subtitle">Choose Your Seats</h2>

          <div className="seat-legend">
            <div className="legend-item"><div className="seat-dot available"></div>Available</div>
            <div className="legend-item"><div className="seat-dot selected"></div>Selected</div>
            <div className="legend-item"><div className="seat-dot held"></div>Held (Checkout)</div>
            <div className="legend-item"><div className="seat-dot booked"></div>Booked</div>
            <div className="legend-item"><div className="seat-dot offered"></div>Waitlist Offer</div>
            <div className="legend-item"><div className="seat-dot blocked"></div>Blocked</div>
          </div>

          <div className="category-legend">
            {Object.entries(categories).map(([id, cat]) => (
              <div key={id} className="category-item">
                <div className="category-color" style={{ background: cat.color || '#6366f1' }}></div>
                <span>{cat.name} — ₹{cat.price}</span>
              </div>
            ))}
          </div>

          <div className="screen-indicator">
            <div className="screen-bar"></div>
            <span>STAGE / SCREEN</span>
          </div>

          <div className="seat-map">
            {Object.entries(seatsByRow).map(([row, rowSeats]) => (
              <div key={row} className="seat-row">
                <span className="row-label">{row}</span>
                <div className="seats">
                  {rowSeats.map(seat => {
                    const isSelected = selectedSeats.find(s => s.id === seat.id)
                    const seatClass = isSelected ? 'selected' : seat.status.toLowerCase()
                    const isClickable = seat.status === 'AVAILABLE' && !holdResponse
                    return (
                      <button
                        key={seat.id}
                        className={`seat ${seatClass}`}
                        style={{ borderColor: seat.categoryColor || '#6366f1' }}
                        disabled={!isClickable}
                        onClick={() => toggleSeat(seat)}
                        title={`${seat.label} - ${seat.categoryName} - ₹${seat.price} (${seat.status})`}
                      >
                        {seat.colNumber}
                      </button>
                    )
                  })}
                </div>
              </div>
            ))}
          </div>

          {seats.length === 0 && <p className="no-data">No seats configured for this event.</p>}
        </div>

        {/* Selection Summary / Checkout Action */}
        {(selectedSeats.length > 0 || holdResponse) && (
          <div className="checkout-panel">
            {holdResponse ? (
              <>
                <div className="hold-timer">
                  <span className="timer-icon">⏱️</span>
                  <span className="timer-text">
                    {Math.floor(countdown / 60)}:{(countdown % 60).toString().padStart(2, '0')}
                  </span>
                  <span className="timer-label">remaining to complete your purchase</span>
                </div>
                <div className="checkout-summary">
                  <div className="summary-seats">
                    {selectedSeats.map(s => (
                      <span key={s.id} className="seat-chip">{s.label} ({s.categoryName}) • ₹{s.price}</span>
                    ))}
                  </div>
                  <div className="summary-total">
                    <span>Total Amount</span>
                    <span className="total-price">₹{totalPrice.toFixed(2)}</span>
                  </div>
                </div>
                <div className="checkout-actions">
                  <button className="btn btn-outline" onClick={releaseHold}>Cancel Selection</button>
                  <button className="btn btn-primary btn-lg" onClick={confirmBooking} disabled={actionLoading}>
                    {actionLoading ? 'Confirming...' : '💳 Confirm Booking'}
                  </button>
                </div>
              </>
            ) : (
              <>
                <div className="checkout-summary">
                  <div className="summary-seats">
                    {selectedSeats.map(s => (
                      <span key={s.id} className="seat-chip">{s.label} ({s.categoryName}) • ₹{s.price}</span>
                    ))}
                  </div>
                  <div className="summary-total">
                    <span>Total ({selectedSeats.length} seat{selectedSeats.length > 1 ? 's' : ''})</span>
                    <span className="total-price">₹{totalPrice.toFixed(2)}</span>
                  </div>
                </div>
                <button className="btn btn-primary btn-lg" onClick={holdSeats} disabled={actionLoading}>
                  {actionLoading ? 'Holding Seats...' : '🔒 Reserve & Proceed to Pay'}
                </button>
              </>
            )}
          </div>
        )}

        {/* Waitlist option when sold out */}
        {event.availableSeats === 0 && user && event.categories && (
          <WaitlistSection eventId={event.id} categories={event.categories} />
        )}
      </div>
    </div>
  )
}

// ==================== Waitlist Section ====================
function WaitlistSection({ eventId, categories }) {
  const [joined, setJoined] = useState({})
  const [error, setError] = useState('')
  const [msg, setMsg] = useState('')

  const joinWaitlist = async (categoryId) => {
    setError('')
    setMsg('')
    try {
      const res = await API.post(`/events/${eventId}/waitlist`, { categoryId })
      setJoined(prev => ({ ...prev, [categoryId]: true }))
      setMsg(`Joined waitlist at position #${res.data?.data?.position || 1}!`)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to join waitlist')
    }
  }

  const soldOutCategories = categories.filter(c => c.available === 0)
  if (soldOutCategories.length === 0) return null

  return (
    <div className="waitlist-section">
      <h3>🔔 Sold Out? Join the Queue</h3>
      <p>Select your preferred category. If any ticket is cancelled or released, you will be auto-assigned next in line.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}
      <div className="waitlist-categories">
        {soldOutCategories.map(cat => (
          <div key={cat.id} className="waitlist-category">
            <span>{cat.name} — ₹{cat.price}</span>
            {joined[cat.id] ? (
              <span className="badge badge-success">✓ Queued</span>
            ) : (
              <button className="btn btn-sm btn-outline" onClick={() => joinWaitlist(cat.id)}>
                Join Waitlist
              </button>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}

// ==================== Auth Pages ====================
function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('customer@example.com')
  const [password, setPassword] = useState('Customer@123')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      const data = await login(email, password)
      navigate(data.role === 'CUSTOMER' ? '/events' : '/dashboard')
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password')
    }
    setLoading(false)
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Welcome Back</h1>
        <p className="auth-subtitle">Sign in to book tickets or manage events</p>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Email Address</label>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input type="password" value={password} onChange={e => setPassword(e.target.value)} required />
          </div>
          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <p className="auth-link">
          Don't have an account? <Link to="/register">Sign up</Link>
        </p>
        <div className="demo-credentials">
          <p><strong>Demo Seed Accounts:</strong></p>
          <p>👤 <strong>Customer:</strong> customer@example.com / Customer@123</p>
          <p>🎪 <strong>Organiser:</strong> organiser@example.com / Organiser@123</p>
          <p>🛡️ <strong>Admin:</strong> admin@example.com / Admin@123</p>
        </div>
      </div>
    </div>
  )
}

function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '', firstName: '', lastName: '', role: 'CUSTOMER' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      await register(form)
      navigate('/events')
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed')
    }
    setLoading(false)
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Create Account</h1>
        <p className="auth-subtitle">Join BookMyTicket today</p>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-row">
            <div className="form-group">
              <label>First Name</label>
              <input value={form.firstName} onChange={e => setForm({...form, firstName: e.target.value})} required />
            </div>
            <div className="form-group">
              <label>Last Name</label>
              <input value={form.lastName} onChange={e => setForm({...form, lastName: e.target.value})} required />
            </div>
          </div>
          <div className="form-group">
            <label>Email Address</label>
            <input type="email" value={form.email} onChange={e => setForm({...form, email: e.target.value})} required />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input type="password" value={form.password} onChange={e => setForm({...form, password: e.target.value})} required minLength={6} />
          </div>
          <div className="form-group">
            <label>Role</label>
            <select value={form.role} onChange={e => setForm({...form, role: e.target.value})}>
              <option value="CUSTOMER">Customer (Book & Attend Events)</option>
              <option value="ORGANISER">Organiser (Create & Manage Shows)</option>
            </select>
          </div>
          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Creating...' : 'Create Account'}
          </button>
        </form>
        <p className="auth-link">Already have an account? <Link to="/login">Sign in</Link></p>
      </div>
    </div>
  )
}

// ==================== Bookings History Page ====================
function BookingsPage() {
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/bookings').then(res => {
      setBookings(res.data?.data?.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <h1 className="page-title">My Tickets & Bookings</h1>
      {bookings.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">🎫</span>
          <h3>No bookings yet</h3>
          <p>Check out the latest movies and concerts to get your tickets!</p>
          <Link to="/events" className="btn btn-primary">Browse Events</Link>
        </div>
      ) : (
        <div className="bookings-list">
          {bookings.map(booking => (
            <Link to={`/bookings/${booking.id}`} key={booking.id} className="booking-card">
              <div className="booking-info">
                <h3>{booking.event?.title}</h3>
                <div className="booking-meta">
                  <span>📅 {booking.event?.eventDate ? new Date(booking.event.eventDate).toLocaleDateString() : ''}</span>
                  <span>📍 {booking.event?.venueName}</span>
                  <span>Ref: <strong>{booking.reference}</strong></span>
                </div>
              </div>
              <div className="booking-right">
                <span className={`status-badge status-${booking.status?.toLowerCase()}`}>
                  {booking.status}
                </span>
                <span className="booking-amount">₹{booking.totalAmount}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}

// ==================== Booking Detail Page ====================
function BookingDetailPage() {
  const { id: bookingId } = useParams()
  const [booking, setBooking] = useState(null)
  const [loading, setLoading] = useState(true)
  const [cancelling, setCancelling] = useState(false)

  useEffect(() => {
    API.get(`/bookings/${bookingId}`).then(res => {
      setBooking(res.data.data)
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [bookingId])

  const cancelBooking = async () => {
    if (!confirm('Are you sure you want to cancel this booking? The seats will be immediately released to the waitlist.')) return
    setCancelling(true)
    try {
      const res = await API.post(`/bookings/${bookingId}/cancel`)
      setBooking(res.data.data)
    } catch (err) {
      alert(err.response?.data?.message || 'Cancellation failed')
    }
    setCancelling(false)
  }

  if (loading) return <LoadingSpinner />
  if (!booking) return <div className="page-container"><p>Booking not found</p></div>

  return (
    <div className="page-container">
      <div className="booking-detail">
        <div className="booking-detail-header">
          <div>
            <span className={`status-badge status-${booking.status?.toLowerCase()}`}>{booking.status}</span>
            <h1>Booking Ref: {booking.reference}</h1>
          </div>
          {booking.status === 'CONFIRMED' && (
            <button className="btn btn-danger" onClick={cancelBooking} disabled={cancelling}>
              {cancelling ? 'Cancelling...' : 'Cancel Booking'}
            </button>
          )}
        </div>

        <div className="booking-detail-grid">
          <div className="detail-card">
            <h3>Event Information</h3>
            <div className="detail-rows">
              <div><span>Event Title</span><span><strong>{booking.event?.title}</strong></span></div>
              <div><span>Type</span><span>{booking.event?.eventType}</span></div>
              <div><span>Date</span><span>{booking.event?.eventDate ? new Date(booking.event.eventDate).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) : ''}</span></div>
              <div><span>Time</span><span>{booking.event?.startTime?.substring(0, 5)}</span></div>
              <div><span>Venue</span><span>{booking.event?.venueName}, {booking.event?.venueCity}</span></div>
            </div>
          </div>

          <div className="detail-card">
            <h3>Seats & Pricing</h3>
            <div className="detail-rows">
              {booking.seats?.map((seat, i) => (
                <div key={i}>
                  <span>Seat {seat.seatLabel} ({seat.categoryName})</span>
                  <span>₹{seat.pricePaid}</span>
                </div>
              ))}
              <div className="total-row">
                <span><strong>Total Paid</strong></span>
                <span style={{ color: 'var(--primary-light)', fontSize: '18px' }}><strong>₹{booking.totalAmount}</strong></span>
              </div>
            </div>
          </div>

          {booking.qrCodeData && booking.status === 'CONFIRMED' && (
            <div className="detail-card qr-card">
              <h3>Digital QR Pass</h3>
              <img src={booking.qrCodeData} alt="Ticket QR" className="qr-image" />
              <p className="qr-ref">{booking.reference}</p>
              <p className="qr-hint">Scan at the venue gate for instant admission</p>
            </div>
          )}
        </div>

        <div className="booking-timestamp">
          <span>Booked on: {new Date(booking.createdAt).toLocaleString()}</span>
          {booking.cancelledAt && <span> • Cancelled on: {new Date(booking.cancelledAt).toLocaleString()}</span>}
        </div>
      </div>
    </div>
  )
}

// ==================== Waitlist Page ====================
function WaitlistPage() {
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(true)

  const fetchWaitlist = () => {
    API.get('/waitlist/my-entries').then(res => {
      setEntries(res.data.data || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }

  useEffect(() => {
    fetchWaitlist()
  }, [])

  const cancelEntry = async (entryId) => {
    try {
      await API.post(`/waitlist/${entryId}/cancel`)
      fetchWaitlist()
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to cancel')
    }
  }

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <h1 className="page-title">My Event Waitlists</h1>
      {entries.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">📋</span>
          <h3>No active waitlists</h3>
          <p>When popular events sell out, you can queue up to claim cancelled seats.</p>
        </div>
      ) : (
        <div className="bookings-list">
          {entries.map(entry => (
            <div key={entry.id} className="booking-card">
              <div className="booking-info">
                <h3>{entry.eventTitle}</h3>
                <div className="booking-meta">
                  <span>Category: <strong>{entry.categoryName}</strong></span>
                  {entry.status === 'WAITING' && <span>Queue Position: <strong>#{entry.position}</strong></span>}
                </div>
                {entry.offer && (
                  <div className="offer-info">
                    <span>🎉 <strong>Seat {entry.offer.seatLabel}</strong> is offered to you!</span>
                    <span>Expires: {new Date(entry.offer.expiresAt).toLocaleTimeString()}</span>
                    <Link to={`/waitlist/accept/${entry.offer.token}`} className="btn btn-primary btn-sm">
                      Accept & Confirm
                    </Link>
                  </div>
                )}
              </div>
              <div className="booking-right">
                <span className={`status-badge status-${entry.status?.toLowerCase()}`}>{entry.status}</span>
                {(entry.status === 'WAITING' || entry.status === 'OFFERED') && (
                  <button className="btn btn-sm btn-outline" onClick={() => cancelEntry(entry.id)}>Leave Queue</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

// ==================== Waitlist Accept Page ====================
function WaitlistAcceptPage() {
  const { token } = useParams()
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.post(`/waitlist/offers/${token}/accept`).then(res => {
      setResult(res.data)
      setLoading(false)
    }).catch(err => {
      setError(err.response?.data?.message || 'This offer is expired or already claimed.')
      setLoading(false)
    })
  }, [token])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <div className="auth-card" style={{ maxWidth: 500, margin: '60px auto' }}>
        {result?.success ? (
          <>
            <div className="success-icon">🎉</div>
            <h1>Seat Offer Accepted!</h1>
            <p>Your ticket reference: <strong>{result.bookingReference}</strong></p>
            <p>{result.message}</p>
            <Link to="/bookings" className="btn btn-primary btn-full">View My Bookings</Link>
          </>
        ) : (
          <>
            <div className="error-icon">❌</div>
            <h1>Offer Unavailable</h1>
            <p>{error}</p>
            <Link to="/events" className="btn btn-primary btn-full">Explore Events</Link>
          </>
        )}
      </div>
    </div>
  )
}

// ==================== Organiser Dashboard ====================
function DashboardPage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/events/organiser/my-events').then(res => {
      setEvents(res.data.data?.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <div className="dashboard-header">
        <div>
          <h1 className="page-title" style={{ marginBottom: '4px' }}>Organiser Console</h1>
          <p style={{ color: 'var(--text-secondary)' }}>Manage your shows, monitor live seat occupancy & revenue</p>
        </div>
        <Link to="/events/create" className="btn btn-primary">+ Create New Event</Link>
      </div>

      {events.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">🎪</span>
          <h3>No events hosted yet</h3>
          <p>Create your first event, set category pricing, and start selling tickets.</p>
          <Link to="/events/create" className="btn btn-primary">Create Event</Link>
        </div>
      ) : (
        <div className="dashboard-events">
          {events.map(event => (
            <div key={event.id} className="dashboard-event-card">
              <div className="de-header">
                <h3>{event.title}</h3>
                <span className={`status-badge status-${event.status?.toLowerCase()}`}>{event.status}</span>
              </div>
              <div className="de-stats">
                <div className="de-stat">
                  <span className="de-stat-value">{event.totalSeats}</span>
                  <span className="de-stat-label">Total</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value" style={{ color: 'var(--danger)' }}>{event.bookedSeats}</span>
                  <span className="de-stat-label">Booked</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value" style={{ color: 'var(--success)' }}>{event.availableSeats}</span>
                  <span className="de-stat-label">Available</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value" style={{ color: 'var(--accent)' }}>
                    {event.totalSeats > 0 ? Math.round((event.bookedSeats / event.totalSeats) * 100) : 0}%
                  </span>
                  <span className="de-stat-label">Occupancy</span>
                </div>
              </div>
              <div className="de-meta">
                <span>📅 {event.eventDate ? new Date(event.eventDate).toLocaleDateString() : ''}</span>
                <span>📍 {event.venue?.name}</span>
              </div>
              <div className="de-actions">
                <Link to={`/events/${event.id}`} className="btn btn-sm btn-outline">Seat Map</Link>
                <Link to={`/events/${event.id}/stats`} className="btn btn-sm btn-primary">Analytics</Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

// ==================== Event Stats Page ====================
function EventStatsPage() {
  const { id: eventId } = useParams()
  const [stats, setStats] = useState(null)
  const [event, setEvent] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      API.get(`/events/${eventId}/stats`),
      API.get(`/events/${eventId}`)
    ]).then(([statsRes, eventRes]) => {
      setStats(statsRes.data.data)
      setEvent(eventRes.data.data)
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [eventId])

  if (loading) return <LoadingSpinner />
  if (!stats) return <div className="page-container"><p>Stats not available</p></div>

  return (
    <div className="page-container">
      <h1 className="page-title">Analytics — {event?.title}</h1>
      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-card-value">{stats.totalSeats}</span>
          <span className="stat-card-label">Total Capacity</span>
        </div>
        <div className="stat-card stat-booked">
          <span className="stat-card-value">{stats.bookedSeats}</span>
          <span className="stat-card-label">Booked Seats</span>
        </div>
        <div className="stat-card stat-available">
          <span className="stat-card-value">{stats.availableSeats}</span>
          <span className="stat-card-label">Available Seats</span>
        </div>
        <div className="stat-card stat-held">
          <span className="stat-card-value">{stats.heldSeats}</span>
          <span className="stat-card-label">Active Holds</span>
        </div>
        <div className="stat-card stat-occupancy">
          <span className="stat-card-value">{stats.occupancyPercentage?.toFixed(1)}%</span>
          <span className="stat-card-label">Occupancy Rate</span>
        </div>
      </div>
      {stats.categories && (
        <div className="category-stats" style={{ marginTop: '28px' }}>
          <h2>Category Breakdown</h2>
          <table className="data-table">
            <thead>
              <tr><th>Category</th><th>Total Seats</th><th>Booked</th><th>Available</th></tr>
            </thead>
            <tbody>
              {stats.categories.map(cat => (
                <tr key={cat.categoryId}>
                  <td><strong>{cat.categoryName}</strong></td>
                  <td>{cat.total}</td>
                  <td style={{ color: 'var(--danger)' }}>{cat.booked}</td>
                  <td style={{ color: 'var(--success)' }}>{cat.available}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}

// ==================== Admin Page ====================
function AdminPage() {
  const [venues, setVenues] = useState([])
  const [users, setUsers] = useState([])
  const [tab, setTab] = useState('venues')
  const [loading, setLoading] = useState(true)
  const [showVenueModal, setShowVenueModal] = useState(false)
  const [newVenue, setNewVenue] = useState({ name: '', address: '', city: '' })

  const loadData = () => {
    setLoading(true)
    if (tab === 'venues') {
      API.get('/admin/venues').then(res => {
        setVenues(res.data.data || [])
        setLoading(false)
      }).catch(() => setLoading(false))
    } else {
      API.get('/admin/users').then(res => {
        setUsers(res.data.data?.content || [])
        setLoading(false)
      }).catch(() => setLoading(false))
    }
  }

  useEffect(() => {
    loadData()
  }, [tab])

  const handleCreateVenue = async (e) => {
    e.preventDefault()
    try {
      await API.post('/admin/venues', newVenue)
      setShowVenueModal(false)
      setNewVenue({ name: '', address: '', city: '' })
      loadData()
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create venue')
    }
  }

  const toggleUser = async (userId, currentStatus) => {
    try {
      await API.put(`/admin/users/${userId}/status`, { active: !currentStatus })
      loadData()
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update user status')
    }
  }

  return (
    <div className="page-container">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px' }}>
        <h1 className="page-title" style={{ marginBottom: 0 }}>System Administration</h1>
        {tab === 'venues' && (
          <button className="btn btn-primary" onClick={() => setShowVenueModal(true)}>+ Add Venue</button>
        )}
      </div>

      <div className="tab-bar">
        <button className={`tab ${tab === 'venues' ? 'active' : ''}`} onClick={() => setTab('venues')}>Venues & Layouts</button>
        <button className={`tab ${tab === 'users' ? 'active' : ''}`} onClick={() => setTab('users')}>User Management</button>
      </div>

      {showVenueModal && (
        <div style={{ background: 'var(--bg-card)', padding: '24px', borderRadius: '12px', border: '1px solid var(--border)', marginBottom: '24px' }}>
          <h3>Add New Venue</h3>
          <form onSubmit={handleCreateVenue} style={{ marginTop: '14px' }}>
            <div className="form-row">
              <div className="form-group">
                <label>Venue Name</label>
                <input required value={newVenue.name} onChange={e => setNewVenue({ ...newVenue, name: e.target.value })} placeholder="e.g. Royal Arena" />
              </div>
              <div className="form-group">
                <label>City</label>
                <input required value={newVenue.city} onChange={e => setNewVenue({ ...newVenue, city: e.target.value })} placeholder="e.g. Mumbai" />
              </div>
            </div>
            <div className="form-group">
              <label>Address</label>
              <input required value={newVenue.address} onChange={e => setNewVenue({ ...newVenue, address: e.target.value })} placeholder="e.g. 45 Marine Drive" />
            </div>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button type="submit" className="btn btn-primary">Create Venue</button>
              <button type="button" className="btn btn-outline" onClick={() => setShowVenueModal(false)}>Cancel</button>
            </div>
          </form>
        </div>
      )}

      {loading ? <LoadingSpinner /> : tab === 'venues' ? (
        <div className="admin-list">
          {venues.map(venue => (
            <div key={venue.id} className="admin-card">
              <h3>{venue.name}</h3>
              <p>📍 {venue.address}, {venue.city}</p>
              <p>💺 Total Capacity: <strong>{venue.totalCapacity} seats</strong></p>
            </div>
          ))}
        </div>
      ) : (
        <table className="data-table">
          <thead>
            <tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Action</th></tr>
          </thead>
          <tbody>
            {users.map(u => (
              <tr key={u.id}>
                <td><strong>{u.firstName} {u.lastName}</strong></td>
                <td>{u.email}</td>
                <td><span className={`role-badge role-${u.role?.toLowerCase()}`}>{u.role}</span></td>
                <td><span className={u.active ? 'text-success' : 'text-danger'}>{u.active ? 'Active' : 'Deactivated'}</span></td>
                <td>
                  <button className="btn btn-sm btn-outline" onClick={() => toggleUser(u.id, u.active)}>
                    {u.active ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  )
}

// ==================== Loading Spinner ====================
function LoadingSpinner() {
  return (
    <div className="loading-container">
      <div className="spinner"></div>
    </div>
  )
}

// ==================== App Component ====================
function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Navbar />
        <main className="main-content">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/events" element={<EventsPage />} />
            <Route path="/events/create" element={<ProtectedRoute roles={['ORGANISER', 'ADMIN']}><CreateEventPage /></ProtectedRoute>} />
            <Route path="/events/:id" element={<EventDetailPage />} />
            <Route path="/events/:id/stats" element={<ProtectedRoute roles={['ORGANISER', 'ADMIN']}><EventStatsPage /></ProtectedRoute>} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/bookings" element={<ProtectedRoute><BookingsPage /></ProtectedRoute>} />
            <Route path="/bookings/:id" element={<ProtectedRoute><BookingDetailPage /></ProtectedRoute>} />
            <Route path="/waitlist" element={<ProtectedRoute><WaitlistPage /></ProtectedRoute>} />
            <Route path="/waitlist/accept/:token" element={<WaitlistAcceptPage />} />
            <Route path="/dashboard" element={<ProtectedRoute roles={['ORGANISER', 'ADMIN']}><DashboardPage /></ProtectedRoute>} />
            <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><AdminPage /></ProtectedRoute>} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
        <footer className="footer">
          <p>© 2026 BookMyTicket — Enterprise Concurrency Ticket Booking Platform</p>
        </footer>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
