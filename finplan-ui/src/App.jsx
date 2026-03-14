import TransactionPage from './pages/transactions/TransactionPage';

function App() {
  return (
    <div style={{ maxWidth: '100%', margin: 0 }}>
      <header style={{ background: '#1e3a5f', color: '#fff', padding: '0.5rem 1rem', marginBottom: '0' }}>
        <h1 style={{ margin: 0, fontSize: '1.2rem' }}>FinPlan</h1>
      </header>
      <main>
        <TransactionPage />
      </main>
    </div>
  );
}

export default App;
