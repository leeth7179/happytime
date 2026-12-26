/** 예약 중인 수량. lot 을 주면 그 유통기한을 지정한 예약만 */
export const reservedQty = (shipments, itemCode, lot, skipId) =>
  shipments
    .filter((s) => s.status === 'RESERVED' && s.id !== skipId)
    .flatMap((s) => s.lines)
    .filter((l) => l.itemCode === itemCode && (lot === undefined || l.lot === lot))
    .reduce((sum, l) => sum + l.qty, 0);
