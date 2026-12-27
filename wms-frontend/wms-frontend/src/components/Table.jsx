export default function Table({ head, rows, empty = '아직 내역이 없습니다' }) {
  return (
    <div className="table cards">
      <table>
        <thead><tr>{head.map((h, i) => <th key={i}>{h}</th>)}</tr></thead>
        <tbody>
          {rows.map(({ key, cells }) => (
            <tr key={key}>{cells.map((c, i) => <td key={i} data-label={head[i]}>{c}</td>)}</tr>
          ))}
          {!rows.length && <tr><td colSpan={head.length}>{empty}</td></tr>}
        </tbody>
      </table>
    </div>
  );
}
