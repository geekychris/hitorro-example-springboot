import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Health', method: 'GET', path: '/wire/health' },
  { label: 'Search', method: 'GET', path: '/wire/search', query: 'index=demo&q=*:*&limit=5' },
  { label: 'Search (NDJSON stream)', method: 'GET', path: '/wire/search/stream', query: 'index=demo&q=*:*&limit=5' },
  { label: 'Fetch document', method: 'GET', path: '/wire/documents/doc-001' },
];

export default function WireTransportPage() {
  return <PlaygroundSection title="Wire transport" intro="The HTTP protocol hitorro-retrieval's remote search provider and document store speak, served under /api/wire." specs={specs} />;
}
