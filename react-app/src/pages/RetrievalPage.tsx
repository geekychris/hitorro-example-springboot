import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Status', method: 'GET', path: '/retrieval/status' },
  { label: 'List datasets', method: 'GET', path: '/retrieval/datasets' },
  { label: 'Create index', method: 'POST', path: '/retrieval/indexes', body: '{"name":"demo","typeName":"demo_document"}' },
  { label: 'Load demo documents', method: 'POST', path: '/retrieval/indexes/demo/documents', body: '{"source":"dataset"}' },
  { label: 'List indexes', method: 'GET', path: '/retrieval/indexes' },
  { label: 'Searchable fields', method: 'GET', path: '/retrieval/fields/demo' },
  {
    label: 'Execute retrieval',
    method: 'POST',
    path: '/retrieval/execute',
    body: JSON.stringify({ indexName: 'demo', query: { query: '*:*' } }, null, 2),
  },
  { label: 'Index stats (viewer)', method: 'GET', path: '/retrieval/viewer/demo/stats' },
  { label: 'Delete index', method: 'DELETE', path: '/retrieval/indexes/demo' },
];

export default function RetrievalPage() {
  return <PlaygroundSection title="Retrieval" intro="Create an in-memory index, load the demo dataset, run retrieval pipelines (/api/retrieval)." specs={specs} />;
}
