import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Status', method: 'GET', path: '/unittime/status' },
  { label: 'Categories', method: 'GET', path: '/unittime/categories' },
  { label: 'Run benchmarks', method: 'GET', path: '/unittime/run', query: 'filter=&ghz=0', description: 'Leave filter empty to run all categories (slow).' },
];

export default function UnitTimePage() {
  return <PlaygroundSection title="Unit time" intro="Micro-benchmarks of basic operations, normalised to a clock speed (/api/unittime)." specs={specs} />;
}
