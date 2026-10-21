import { useGetHistoricalTaskValuations } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskValuationGraph.module.css";

const CHART = { width: 640, height: 200, paddingX: 44, paddingY: 24 };
const TICK_COUNT = 3;
const MAX_X_LABELS = 4;

export const TaskValuationGraph = ({ taskId }: { taskId: number }) => {
  const { data, isPending, isError } = useGetHistoricalTaskValuations(taskId, { fetcher: orvalFetcher });
  const valuations = data?.data ?? [];

  const body = () => {
    if (isPending) return <p className={styles.status}>Loading valuation history...</p>;
    if (isError) return <p className={styles.error}>Could not load the valuation history.</p>;
    if (valuations.length === 0) return <p className={styles.empty}>This task has not been valued yet.</p>;
    return <Chart valuations={valuations} />;
  };

  return (
    <section className={styles.container} aria-label="Task valuation over time">
      <header className={styles.header}>
        <h2 className={styles.title}>Value over time</h2>
        <p className={styles.subtitle}>Hourly valuation recorded for this task</p>
      </header>
      {body()}
    </section>
  );
};

const Chart = ({ valuations }: { valuations: { timestamp: string; value: number }[] }) => {
  // El backend devuelve el histórico en orden de inserción: se ordena por fecha
  // por las dudas y se descartan timestamps inválidos.
  const points = valuations
    .map((valuation) => ({ time: new Date(valuation.timestamp).getTime(), value: valuation.value }))
    .filter((point) => !Number.isNaN(point.time))
    .sort((a, b) => a.time - b.time);

  if (points.length === 0) return <p className={styles.empty}>This task has not been valued yet.</p>;

  const { width, height, paddingX, paddingY } = CHART;
  const innerWidth = width - paddingX * 2;
  const innerHeight = height - paddingY * 2;

  const minTime = points[0].time;
  const maxTime = points[points.length - 1].time;
  const timeRange = maxTime - minTime;

  const values = points.map((point) => point.value);
  const minValue = Math.min(...values);
  const maxValue = Math.max(...values);

  // El eje Y siempre incluye el cero para que las alturas sean comparables.
  const yMin = Math.min(0, minValue);
  const yMax = Math.max(1, maxValue);
  const valueRange = yMax - yMin;

  // Con un único punto la serie se dibuja al medio del gráfico.
  const x = (time: number) =>
    timeRange === 0 ? paddingX + innerWidth / 2 : paddingX + ((time - minTime) / timeRange) * innerWidth;
  const y = (value: number) => paddingY + innerHeight - ((value - yMin) / valueRange) * innerHeight;

  const coords = points.map((point) => ({ ...point, x: x(point.time), y: y(point.value) }));
  const linePath = coords.map((point, index) => `${index === 0 ? "M" : "L"} ${point.x} ${point.y}`).join(" ");
  const areaPath = `${linePath} L ${coords[coords.length - 1].x} ${paddingY + innerHeight} L ${coords[0].x} ${paddingY + innerHeight} Z`;

  const valueTicks = Array.from({ length: TICK_COUNT + 1 }, (_, index) => yMin + (valueRange * index) / TICK_COUNT);
  const timeLabels = pickTimeLabels(coords, MAX_X_LABELS);

  return (
    <svg
      className={styles.chart}
      viewBox={`0 0 ${width} ${height}`}
      preserveAspectRatio="none"
      role="img"
      aria-label={`Valuation history with ${coords.length} data points`}
    >
      {valueTicks.map((tick) => (
        <g key={tick}>
          <line className={styles.gridLine} x1={paddingX} x2={width - paddingX} y1={y(tick)} y2={y(tick)} />
          <text className={styles.axisLabel} x={paddingX - 8} y={y(tick) + 3} textAnchor="end">
            {Math.round(tick)}
          </text>
        </g>
      ))}

      <path className={styles.area} d={areaPath} />
      <path className={styles.line} d={linePath} />

      {coords.map((point) => (
        <circle key={point.time} className={styles.point} cx={point.x} cy={point.y} r={3.5}>
          <title>{`${formatTimestamp(point.time)}: ${point.value}`}</title>
        </circle>
      ))}

      {timeLabels.map((point) => (
        <text
          key={`label-${point.time}`}
          className={styles.axisLabel}
          x={point.x}
          y={height - 4}
          textAnchor={point.anchor}
        >
          {formatTimestamp(point.time)}
        </text>
      ))}
    </svg>
  );
};

// Reparte las etiquetas del eje X para que no se superpongan.
const pickTimeLabels = (
  points: { time: number; x: number }[],
  maxLabels: number,
): { time: number; x: number; anchor: "start" | "middle" | "end" }[] => {
  const count = Math.min(maxLabels, points.length);
  const selected =
    count === points.length
      ? points
      : Array.from({ length: count }, (_, index) => points[Math.round((index * (points.length - 1)) / (count - 1))]);

  return dedupeByTime(selected).map((point) => {
    const anchor =
      point.x <= CHART.paddingX + 1 ? "start" : point.x >= CHART.width - CHART.paddingX - 1 ? "end" : "middle";
    return { ...point, anchor };
  });
};

const dedupeByTime = <T extends { time: number }>(points: T[]): T[] =>
  points.filter((point, index) => points.findIndex((other) => other.time === point.time) === index);

const formatTimestamp = (time: number) =>
  new Date(time).toLocaleString("en-US", { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
