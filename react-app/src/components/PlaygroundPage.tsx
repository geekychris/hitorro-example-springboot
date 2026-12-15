import EndpointPanel, { EndpointSpec } from './EndpointPanel';

export default function PlaygroundSection({ title, intro, specs }: { title: string; intro: string; specs: EndpointSpec[] }) {
  return (
    <div>
      <h2>{title}</h2>
      <p>{intro}</p>
      {specs.map((s) => (
        <EndpointPanel key={s.method + s.path + s.label} spec={s} />
      ))}
    </div>
  );
}
