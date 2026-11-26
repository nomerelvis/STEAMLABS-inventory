import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { StatusBadge } from './StatusBadge'

describe('StatusBadge', () => {
  it('renders a readable stock status', () => {
    render(<StatusBadge status="LOW_STOCK" />)

    expect(screen.getByText('low stock')).toBeTruthy()
  })

  it('keeps unknown server statuses readable without assuming a style variant', () => {
    render(<StatusBadge status="IN_REVIEW" />)

    expect(screen.getByText('in review')).toBeTruthy()
  })
})
