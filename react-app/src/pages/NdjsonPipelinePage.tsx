import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Dataset count', method: 'GET', path: '/jvs/pipeline/dataset/count' },
  { label: 'Enrich (iterator)', method: 'POST', path: '/jvs/pipeline/enrich/iterator', body: '{"tags":"basic,segmented,ner"}' },
  { label: 'Enrich (stream)', method: 'POST', path: '/jvs/pipeline/enrich/stream', body: '{"tags":"basic,segmented,ner"}' },
  { label: 'Translate (iterator)', method: 'POST', path: '/jvs/pipeline/translate/iterator', body: '{}', description: 'Needs Ollama.' },
  { label: 'Combined (stream)', method: 'POST', path: '/jvs/pipeline/combined/stream', body: '{}', description: 'Enrich then translate; needs Ollama.' },
  { label: 'Stream to sink', method: 'POST', path: '/jvs/pipeline/bridge/stream-to-sink', body: '{}' },
];

export default function NdjsonPipelinePage() {
  return <PlaygroundSection title="NDJSON pipelines" intro="Run the bundled demo dataset through iterator- and stream-based enrich/translate pipelines (/api/jvs/pipeline). Outputs are written to the server's work directory." specs={specs} />;
}
