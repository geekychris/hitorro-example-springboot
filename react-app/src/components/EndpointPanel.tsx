import { useState } from 'react';
import axios from 'axios';
import ReactJson from '@microlink/react-json-view';

export interface EndpointSpec {
  /** Label shown on the button. */
  label: string;
  method: 'GET' | 'POST' | 'DELETE';
  /** Path under /api, e.g. /nlp/status. May contain {name} placeholders filled from the path field. */
  path: string;
  /** JSON request body for POST (editable). Omitted for GET/DELETE. */
  body?: string;
  /** Query string for GET (editable), e.g. "index=demo&q=*:*". */
  query?: string;
  description?: string;
}

/**
 * One editable request + its JSON response. The playground pages are lists of these, each page
 * calling only its own /api/... prefix.
 */
export default function EndpointPanel({ spec }: { spec: EndpointSpec }) {
  const [path, setPath] = useState(spec.path);
  const [body, setBody] = useState(spec.body ?? '');
  const [query, setQuery] = useState(spec.query ?? '');
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<number | null>(null);
  const [result, setResult] = useState<unknown>(null);
  const [error, setError] = useState<string | null>(null);

  const run = async () => {
    setBusy(true);
    setError(null);
    try {
      let data: unknown = undefined;
      if (spec.method === 'POST' && body.trim()) {
        data = JSON.parse(body);
      }
      const url = '/api' + path + (query ? '?' + query : '');
      const res = await axios.request({
        url,
        method: spec.method,
        data,
        headers: { 'Content-Type': 'application/json' },
        validateStatus: () => true,
        responseType: 'text',
        transformResponse: (r) => r,
      });
      setStatus(res.status);
      const text = String(res.data ?? '');
      try {
        setResult(JSON.parse(text));
      } catch {
        // NDJSON or plain text: show it as is
        setResult(text);
      }
    } catch (e) {
      setStatus(null);
      setResult(null);
      setError(e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="card" style={{ marginBottom: 16 }}>
      <div className="card-header">
        <span className="badge badge-primary">{spec.method}</span> <code>{spec.path}</code> {spec.label}
      </div>
      {spec.description && <p style={{ margin: '4px 0 8px' }}>{spec.description}</p>}
      <div className="form-group">
        <label className="label">Path</label>
        <input className="input" value={path} onChange={(e) => setPath(e.target.value)} />
      </div>
      {spec.method === 'GET' && (
        <div className="form-group">
          <label className="label">Query string</label>
          <input className="input" value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
      )}
      {spec.method === 'POST' && spec.body !== undefined && (
        <div className="form-group">
          <label className="label">Request body (JSON)</label>
          <textarea className="textarea" rows={6} value={body} onChange={(e) => setBody(e.target.value)} />
        </div>
      )}
      <button className="button button-primary" disabled={busy} onClick={run}>
        {busy ? 'Running…' : spec.label}
      </button>
      {error && <div className="alert alert-error" style={{ marginTop: 8 }}>{error}</div>}
      {status !== null && (
        <div style={{ marginTop: 8 }}>
          <span className={`badge ${status < 400 ? 'badge-success' : 'badge-error'}`}>HTTP {status}</span>
          {typeof result === 'string' ? (
            <pre style={{ whiteSpace: 'pre-wrap', maxHeight: 360, overflow: 'auto' }}>{result}</pre>
          ) : (
            <ReactJson src={(result ?? {}) as object} collapsed={2} name={false} displayDataTypes={false} />
          )}
        </div>
      )}
    </div>
  );
}
