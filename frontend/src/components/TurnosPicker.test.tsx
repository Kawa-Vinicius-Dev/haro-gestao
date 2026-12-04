import { fireEvent, render, screen } from '@testing-library/react'
import { useState } from 'react'
import type { TipoTurno } from '@/api/types'
import { Stepper, TurnosPicker } from './TurnosPicker'

function Harness() {
  const [turnos, setTurnos] = useState<TipoTurno[]>([])
  const [n, setN] = useState(0)
  return (
    <>
      <TurnosPicker value={turnos} onChange={setTurnos} config={{ valorManha: 60, valorTarde: 45, valorNoite: 70, valorPorEntrega: 1 }} />
      <Stepper value={n} onChange={setN} label="Entregas" />
      <output>{turnos.join(',')}</output>
    </>
  )
}

describe('TurnosPicker', () => {
  it('marca e desmarca turnos e mostra o valor de cada um', () => {
    render(<Harness />)
    const manha = screen.getByRole('button', { name: /Manhã/ })
    expect(manha).toHaveTextContent('R$')
    fireEvent.click(manha)
    fireEvent.click(screen.getByRole('button', { name: /Noite/ }))
    expect(document.querySelector('output')).toHaveTextContent('MANHA,NOITE')
    fireEvent.click(manha)
    expect(document.querySelector('output')).toHaveTextContent('NOITE')
    expect(manha).toHaveAttribute('aria-pressed', 'false')
  })

  it('stepper não deixa ficar negativo', () => {
    render(<Harness />)
    const input = screen.getByLabelText('Entregas')
    fireEvent.click(screen.getByLabelText('Aumentar'))
    fireEvent.click(screen.getByLabelText('Aumentar'))
    expect(input).toHaveValue('2')
    fireEvent.change(input, { target: { value: '-5' } })
    expect(input).toHaveValue('5')
    fireEvent.change(input, { target: { value: 'abc' } })
    expect(input).toHaveValue('0')
  })

  it('atalhos somam de 5 e 10 sem passar do máximo', () => {
    render(<Harness />)
    fireEvent.click(screen.getByText('+10'))
    fireEvent.click(screen.getByText('+5'))
    expect(screen.getByLabelText('Entregas')).toHaveValue('15')
  })
})
