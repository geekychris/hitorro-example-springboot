import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Status', method: 'GET', path: '/features/status' },
  {
    label: 'Extract',
    method: 'POST',
    path: '/features/extract',
    body: JSON.stringify({ id: 1, title: 'hello world', body: 'one two three four' }, null, 2),
  },
  { label: 'Extracted documents', method: 'GET', path: '/features/extracted' },
  { label: 'Index extracted features', method: 'POST', path: '/features/index' },
  { label: 'Query a feature', method: 'GET', path: '/features/query', query: 'docId=1&feature=word_count' },
  { label: 'Clear', method: 'POST', path: '/features/clear' },
];

export default function FeaturesPage() {
  return <PlaygroundSection title="Features" intro="Extract features from documents, index them and query (/api/features)." specs={specs} />;
}
