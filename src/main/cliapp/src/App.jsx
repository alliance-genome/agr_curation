import { Amplify } from 'aws-amplify';
import cognitoConfig from './cognitoAuthConfig';
import { CookiesProvider } from 'react-cookie';

import { Login } from './Login';
import { AffiliationProvider } from './contexts/AffiliationContext';

import AppRoutes from './routes';
import './App.scss';

Amplify.configure(cognitoConfig);

const App = () => {
	return (
		<CookiesProvider defaultSetOptions={{ path: '/' }}>
			<Login>
				<AffiliationProvider>
					<AppRoutes />
				</AffiliationProvider>
			</Login>
		</CookiesProvider>
	);
};

export default App;
