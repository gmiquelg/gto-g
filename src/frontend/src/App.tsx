import { BrowserRouter, Route, Routes } from 'react-router';
import Home from '@/Pages/Home';
import Study from '@/Pages/Study/Study';
import Train from '@/Pages/Trainer/Train';

/** Paths must match the `route` values of the database menu. */
const App = () => (
    <BrowserRouter>
        <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/trainer" element={<Train />} />
            <Route path="/study" element={<Study />} />
        </Routes>
    </BrowserRouter>
);

export default App;
