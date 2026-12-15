import PlaygroundSection from '../components/PlaygroundPage';
import type { EndpointSpec } from '../components/EndpointPanel';

const specs: EndpointSpec[] = [
  { label: 'Status', method: 'GET', path: '/nlp/status' },
  {
    label: 'Enrich',
    method: 'POST',
    path: '/nlp/enrich',
    description: 'tags: basic, segmented, ner',
    body: JSON.stringify({ json: JSON.stringify({"type":"demo_document","id":{"domain":"ui","did":"d1"},"title":{"mls":[{"lang":"en","text":"Acme Corporation opened an office in London."}]}}), tags: 'basic,segmented,ner' }, null, 2),
  },
];

export default function NlpPage() {
  return <PlaygroundSection title="NLP enrichment" intro="Enrich a JVS document (tokens, segments, entities) via /api/nlp. Entities and POS tags appear only when the runtime's HT_BIN carries the NLP data." specs={specs} />;
}
