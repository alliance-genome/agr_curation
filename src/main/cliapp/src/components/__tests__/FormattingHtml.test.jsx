import React, { createRef } from 'react';
import { render, screen } from '@testing-library/react';
import '../../tools/jest/setupTests';
import { FormattingHtml } from '../FormattingHtml';

describe('FormattingHtml', () => {
	it('Renders formatting tags', () => {
		const { container } = render(<FormattingHtml html="Pax6<sup>Sey</sup>" />);

		expect(container.querySelector('div sup')).toHaveTextContent('Sey');
	});

	it('Shows other markup as text', () => {
		const { container } = render(<FormattingHtml html="Gramd1b<tm1.1Pton <img src=x onerror=alert(1)>" />);

		expect(container.querySelector('img')).toBeNull();
		expect(container.firstChild).toHaveTextContent('Gramd1b<tm1.1Pton <img src=x onerror=alert(1)>');
	});

	it('Renders the element it is given, with the other props and ref', () => {
		const headingRef = createRef();
		render(<FormattingHtml as="h1" ref={headingRef} className="title" title="hover" html="Pax6" />);

		const heading = screen.getByRole('heading', { level: 1 });
		expect(heading).toHaveClass('title');
		expect(heading).toHaveAttribute('title', 'hover');
		expect(headingRef.current).toBe(heading);
	});

	it('Renders an empty element for no text', () => {
		const { container } = render(<FormattingHtml />);

		expect(container.firstChild).toBeEmptyDOMElement();
	});
});
